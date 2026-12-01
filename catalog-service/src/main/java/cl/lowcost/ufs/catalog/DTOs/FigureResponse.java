package cl.lowcost.ufs.catalog.DTOs;

import cl.lowcost.ufs.catalog.Models.Brands;
import cl.lowcost.ufs.catalog.Models.Figure;
import cl.lowcost.ufs.catalog.Models.States;
import cl.lowcost.ufs.catalog.Models.Tag;

import java.math.BigDecimal;
import java.util.List;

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

    public static FigureResponse from(Figure f) {
        return new FigureResponse(f.getId(), f.getName(), f.getBrand(), f.getBrand().getLabel(),
                f.getPrice(), f.getState(), f.getTags().stream().map(Tag::getName).sorted().toList(), f.getUnits(),
                f.getImageUrl(), f.getDescription(), f.isFeatured(),
                // el descuento solo cuenta cuando la figura está en oferta
                f.getState() == States.ON_SALE ? f.getDiscountPercent() : 0);
    }
}
