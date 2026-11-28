package cl.lowcost.ufs.catalog.DTOs;

import java.math.BigDecimal;

// Una línea ya reservada. stockDeducted = false en preventa (no maneja stock).
public record ReservedLine(
        Integer figureId,
        Integer units,
        BigDecimal unitPrice,
        boolean stockDeducted,
        FigureResponse figure) {
}
