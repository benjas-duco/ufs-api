package cl.lowcost.ufs.orders.Services;

import cl.lowcost.ufs.orders.DTOs.FigureResponse;
import cl.lowcost.ufs.orders.DTOs.PurchaseResponse;
import cl.lowcost.ufs.orders.DTOs.ReserveResult;
import cl.lowcost.ufs.orders.DTOs.ReservedLine;
import cl.lowcost.ufs.orders.DTOs.ShippingRequest;
import cl.lowcost.ufs.orders.DTOs.StockLine;
import cl.lowcost.ufs.orders.Models.CartItem;
import cl.lowcost.ufs.orders.Models.Purchase;
import cl.lowcost.ufs.orders.Models.PurchaseItem;
import cl.lowcost.ufs.orders.Models.ShippingInfo;
import cl.lowcost.ufs.orders.Models.States;
import cl.lowcost.ufs.orders.Repos.CartItemRepository;
import cl.lowcost.ufs.orders.Repos.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseRepository purchases;
    private final CartItemRepository cart;
    private final CatalogClient catalog;
    private final UsersClient usersClient;

    // Compra todo el carrito del usuario.
    // 1) el catálogo valida y descuenta el stock (todo o nada)  2) se guarda la compra aquí
    // Si el paso 2 falla, se le devuelve el stock al catálogo.
    @Transactional
    public PurchaseResponse checkout(UUID userId, ShippingRequest req) {
        List<CartItem> items = cart.findByUserIdOrderById(userId);
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El carrito está vacío");
        }

        List<StockLine> lines = items.stream()
                .map(i -> new StockLine(i.getFigureId(), i.getUnits()))
                .toList();
        ReserveResult reserved = catalog.reserve(lines);
        if (reserved == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo reservar el stock");
        }
        if (!reserved.ok()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, String.join("; ", reserved.problems()));
        }

        List<StockLine> deducted = reserved.lines().stream()
                .filter(ReservedLine::stockDeducted)
                .map(l -> new StockLine(l.figureId(), l.units()))
                .toList();
        try {
            Purchase purchase = new Purchase();
            purchase.setUserId(userId);
            purchase.setDate(Instant.now());

            BigDecimal total = BigDecimal.ZERO;
            Map<Integer, FigureResponse> figures = new HashMap<>();
            for (ReservedLine line : reserved.lines()) {
                PurchaseItem item = new PurchaseItem();
                item.setFigureId(line.figureId());
                item.setUnits(line.units());
                item.setUnitPrice(line.unitPrice());
                item.setSent(false);
                purchase.getItems().add(item);
                total = total.add(line.unitPrice().multiply(BigDecimal.valueOf(line.units())));
                figures.put(line.figureId(), line.figure());
            }
            purchase.setTotal(total);
            purchase.attachShipping(toShipping(req));

            purchases.saveAndFlush(purchase);
            cart.deleteByUserId(userId);
            return respond(purchase, figures);
        } catch (RuntimeException e) {
            try {
                catalog.release(deducted);
            } catch (RuntimeException releaseError) {
                log.error("No se pudo devolver el stock reservado: {}", releaseError.getMessage());
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<PurchaseResponse> listMine(UUID userId) {
        return toResponses(purchases.findByUserIdOrderByDateDesc(userId));
    }

    @Transactional(readOnly = true)
    public PurchaseResponse getMine(UUID userId, Integer id) {
        Purchase purchase = purchases.findByIdAndUserId(id, userId)
                .orElseThrow(() -> notFound("Compra no encontrada"));
        return toResponses(List.of(purchase)).get(0);
    }

    // ---------- Shipper / Admin ----------

    // pending = true: compras con ítems por enviar; false: compras completas; null: todas
    @Transactional(readOnly = true)
    public List<PurchaseResponse> listAll(Boolean pending) {
        List<Purchase> all = purchases.findAllByOrderByDateDesc().stream()
                .filter(p -> pending == null || pending == !p.isCompleted())
                .toList();
        return toResponses(all);
    }

    // Marca un ítem como enviado. Las figuras en PRE_SALE todavía no se pueden enviar.
    @Transactional
    public PurchaseResponse markItemSent(Integer purchaseId, Integer figureId) {
        Purchase purchase = purchases.findById(purchaseId)
                .orElseThrow(() -> notFound("Compra no encontrada"));
        PurchaseItem item = purchase.getItems().stream()
                .filter(i -> i.getFigureId().equals(figureId))
                .findFirst()
                .orElseThrow(() -> notFound("Esa figura no está en la compra"));

        Map<Integer, FigureResponse> figures = catalog.figuresByIds(
                purchase.getItems().stream().map(PurchaseItem::getFigureId).toList());

        if (!item.isSent()) {
            FigureResponse figure = figures.get(figureId);
            if (figure != null && figure.state() == States.PRE_SALE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "'" + figure.name() + "' sigue en preventa, aún no se puede enviar");
            }
            item.setSent(true);
        }
        return respond(purchase, figures);
    }

    @Transactional
    public PurchaseResponse updateTracking(Integer purchaseId, String trackingCode) {
        Purchase purchase = purchases.findById(purchaseId)
                .orElseThrow(() -> notFound("Compra no encontrada"));
        if (purchase.getShipping() == null) {
            throw notFound("La compra no tiene datos de envío");
        }
        purchase.getShipping().setTrackingCode(trackingCode.trim());
        return toResponses(List.of(purchase)).get(0);
    }

    // Quita una compra de la cola de pedidos. Solo si todavía no se envió ningún ítem.
    // Ojo: no devuelve el stock; si hace falta, se corrige editando la figura.
    @Transactional
    public void cancel(Integer purchaseId) {
        Purchase purchase = purchases.findById(purchaseId)
                .orElseThrow(() -> notFound("Compra no encontrada"));
        if (purchase.getItems().stream().anyMatch(PurchaseItem::isSent)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La compra ya tiene ítems enviados, no se puede quitar de la cola");
        }
        purchases.delete(purchase);
    }

    // Una sola consulta al catálogo y una a usuarios para todas las compras de la lista
    private List<PurchaseResponse> toResponses(List<Purchase> list) {
        Map<Integer, FigureResponse> figures = catalog.figuresByIds(
                list.stream()
                        .flatMap(p -> p.getItems().stream())
                        .map(PurchaseItem::getFigureId)
                        .collect(Collectors.toSet()));
        Map<UUID, String> nicknames = usersClient.nicknames(
                list.stream().map(Purchase::getUserId).collect(Collectors.toSet()));
        return list.stream().map(p -> PurchaseResponse.from(p, figures, nicknames)).toList();
    }

    private PurchaseResponse respond(Purchase purchase, Map<Integer, FigureResponse> figures) {
        Map<UUID, String> nicknames = usersClient.nicknames(Set.of(purchase.getUserId()));
        return PurchaseResponse.from(purchase, figures, nicknames);
    }

    private ShippingInfo toShipping(ShippingRequest r) {
        ShippingInfo s = new ShippingInfo();
        s.setRecipientName(r.recipientName().trim());
        s.setPhone(r.phone().trim());
        s.setRegion(r.region().trim());
        s.setComuna(r.comuna().trim());
        s.setStreet(r.street().trim());
        s.setStreetNumber(r.streetNumber().trim());
        s.setApartment(r.apartment());
        s.setReference(r.reference());
        return s;
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
