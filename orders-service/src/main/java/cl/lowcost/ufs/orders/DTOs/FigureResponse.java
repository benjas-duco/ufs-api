package cl.lowcost.ufs.orders.DTOs;

import cl.lowcost.ufs.orders.Models.Brands;
import cl.lowcost.ufs.orders.Models.States;

import java.math.BigDecimal;
import java.util.List;

// Así responde el microservicio de catálogo; también es lo que se muestra en el carrito.
public record FigureResponse(
        Integer id,
        String name,
        Brands brand,
        String brandLabel,
        BigDecimal price,
        States state,
        List<String> tags,
        Integer units,
        String imageUrl,
        String description,
        boolean featured,
        Integer discountPercent) {
}
