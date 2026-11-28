package cl.lowcost.ufs.catalog.DTOs;

import java.util.List;

// ok = false -> no se tocó nada y problems explica por qué
public record ReserveResult(boolean ok, List<String> problems, List<ReservedLine> lines) {
}
