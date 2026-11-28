package cl.lowcost.ufs.catalog.DTOs;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockLine(@NotNull Integer figureId, @NotNull @Min(1) Integer units) {
}
