package cl.lowcost.ufs.orders.DTOs;

import java.math.BigDecimal;

public record CartItemResponse(FigureResponse figure, Integer units, BigDecimal subtotal) {
}
