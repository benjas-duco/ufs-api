package cl.lowcost.ufs.orders.DTOs;

import cl.lowcost.ufs.orders.Models.PurchaseItem;

import java.math.BigDecimal;
import java.util.Map;

public record PurchaseItemResponse(
        FigureDTO figure,
        Integer units,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        boolean sent) {

    public static PurchaseItemResponse from(PurchaseItem i, Map<Integer, FigureResponse> figures) {
        FigureResponse f = figures.get(i.getFigureId());
        return new PurchaseItemResponse(
                f == null ? FigureDTO.missing(i.getFigureId()) : FigureDTO.from(f),
                i.getUnits(),
                i.getUnitPrice(),
                i.getUnitPrice().multiply(BigDecimal.valueOf(i.getUnits())),
                i.isSent());
    }
}
