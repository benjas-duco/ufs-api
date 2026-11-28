package cl.lowcost.ufs.orders.DTOs;

import java.math.BigDecimal;

public record ReservedLine(
        Integer figureId,
        Integer units,
        BigDecimal unitPrice,
        boolean stockDeducted,
        FigureResponse figure) {
}
