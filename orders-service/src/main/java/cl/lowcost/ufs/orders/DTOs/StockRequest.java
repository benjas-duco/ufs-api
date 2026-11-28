package cl.lowcost.ufs.orders.DTOs;

import java.util.List;

public record StockRequest(List<StockLine> items) {
}
