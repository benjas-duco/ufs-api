package cl.lowcost.ufs.catalog.DTOs;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record StockRequest(@NotEmpty List<@Valid StockLine> items) {
}
