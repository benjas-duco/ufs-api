package cl.lowcost.ufs.orders.Models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

// userId viene del token (la tabla de usuarios vive en otro microservicio);
// figureId apunta a una figura del catálogo.
@Entity
@Table(name = "cart_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "figure_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "figure_id", nullable = false)
    private Integer figureId;

    @Column(nullable = false)
    private Integer units;
}
