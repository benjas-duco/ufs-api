package cl.lowcost.ufs.orders.DTOs;

import java.util.List;

public record ReserveResult(boolean ok, List<String> problems, List<ReservedLine> lines) {
}
