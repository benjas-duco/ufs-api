package cl.lowcost.ufs.orders.DTOs;

import cl.lowcost.ufs.orders.Models.Brands;
import cl.lowcost.ufs.orders.Models.States;

// Versión simplificada de Figure + State, para las listas de compras
public record FigureDTO(
        Integer id,
        String name,
        Brands brand,
        String imageUrl,
        States state) {

    public static FigureDTO from(FigureResponse f) {
        return new FigureDTO(f.id(), f.name(), f.brand(), f.imageUrl(), f.state());
    }

    // Si el catálogo no devuelve la figura
    public static FigureDTO missing(Integer id) {
        return new FigureDTO(id, "(figura no disponible)", null, null, null);
    }
}
