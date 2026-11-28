package cl.lowcost.ufs.orders.Models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// Struct que vive dentro de Purchase (no se maneja como entidad aparte).
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class PurchaseItem {

    @Column(name = "figure_id", nullable = false)
    private Integer figureId;

    @Column(nullable = false)
    private Integer units;

    // Precio de la figura al momento de comprar
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    // true cuando este ítem ya fue despachado
    @Column(nullable = false)
    private boolean sent;
}
