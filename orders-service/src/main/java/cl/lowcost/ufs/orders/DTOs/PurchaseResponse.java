package cl.lowcost.ufs.orders.DTOs;

import cl.lowcost.ufs.orders.Models.Purchase;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PurchaseResponse(
        Integer id,
        UUID userId,
        String userNickname,
        BigDecimal total,
        Instant date,
        List<PurchaseItemResponse> items,
        ShippingResponse shipping,
        boolean completed) {

    // userNickname es siempre el nickname actual del usuario (se pide al microservicio de usuarios)
    public static PurchaseResponse from(Purchase p, Map<Integer, FigureResponse> figures,
                                        Map<UUID, String> nicknames) {
        return new PurchaseResponse(
                p.getId(),
                p.getUserId(),
                nicknames.getOrDefault(p.getUserId(), "(usuario no disponible)"),
                p.getTotal(),
                p.getDate(),
                p.getItems().stream().map(i -> PurchaseItemResponse.from(i, figures)).toList(),
                p.getShipping() == null ? null : ShippingResponse.from(p.getShipping()),
                p.isCompleted());
    }
}
