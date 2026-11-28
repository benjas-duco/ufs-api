package cl.lowcost.ufs.orders.Services;

import cl.lowcost.ufs.orders.DTOs.CartItemResponse;
import cl.lowcost.ufs.orders.DTOs.CartResponse;
import cl.lowcost.ufs.orders.DTOs.FigureResponse;
import cl.lowcost.ufs.orders.Models.CartItem;
import cl.lowcost.ufs.orders.Models.States;
import cl.lowcost.ufs.orders.Repos.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cart;
    private final CatalogClient catalog;

    @Transactional
    public CartResponse get(UUID userId) {
        return build(userId);
    }

    // Suma unidades si la figura ya estaba en el carrito
    @Transactional
    public CartResponse addItem(UUID userId, Integer figureId, int units) {
        FigureResponse figure = findFigure(figureId);
        CartItem item = cart.findByUserIdAndFigureId(userId, figureId).orElseGet(() -> {
            CartItem created = new CartItem();
            created.setUserId(userId);
            created.setFigureId(figureId);
            created.setUnits(0);
            return created;
        });
        int newUnits = item.getUnits() + units;
        validate(figure, newUnits);
        item.setUnits(newUnits);
        cart.save(item);
        return build(userId);
    }

    // Fija la cantidad exacta de una figura que ya está en el carrito
    @Transactional
    public CartResponse setUnits(UUID userId, Integer figureId, int units) {
        CartItem item = cart.findByUserIdAndFigureId(userId, figureId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Esa figura no está en tu carrito"));
        validate(findFigure(figureId), units);
        item.setUnits(units);
        return build(userId);
    }

    @Transactional
    public CartResponse removeItem(UUID userId, Integer figureId) {
        cart.findByUserIdAndFigureId(userId, figureId).ifPresent(cart::delete);
        return build(userId);
    }

    @Transactional
    public CartResponse clear(UUID userId) {
        cart.deleteByUserId(userId);
        return new CartResponse(List.of(), BigDecimal.ZERO);
    }

    private FigureResponse findFigure(Integer id) {
        FigureResponse figure = catalog.figuresByIds(List.of(id)).get(id);
        if (figure == null || figure.state() == States.DELETED) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Figura no encontrada");
        }
        return figure;
    }

    private void validate(FigureResponse f, int units) {
        if (!f.state().isPurchasable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "'" + f.name() + "' no está disponible para la compra");
        }
        if (f.state().needsStock() && units > f.units()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo quedan " + f.units() + " unidades de '" + f.name() + "'");
        }
    }

    // Arma el carrito con los datos actuales del catálogo.
    // Las figuras que ya no existen o fueron eliminadas se sacan solas del carrito.
    private CartResponse build(UUID userId) {
        List<CartItem> rows = cart.findByUserIdOrderById(userId);
        Map<Integer, FigureResponse> figures = catalog.figuresByIds(
                rows.stream().map(CartItem::getFigureId).toList());

        List<CartItemResponse> items = new ArrayList<>();
        for (CartItem row : rows) {
            FigureResponse figure = figures.get(row.getFigureId());
            if (figure == null || figure.state() == States.DELETED) {
                cart.delete(row);
                continue;
            }
            items.add(new CartItemResponse(figure, row.getUnits(),
                    figure.price().multiply(BigDecimal.valueOf(row.getUnits()))));
        }
        BigDecimal total = items.stream()
                .map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, total);
    }
}
