package cl.lowcost.ufs.orders.Repos;

import cl.lowcost.ufs.orders.Models.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartItemRepository extends JpaRepository<CartItem, Integer> {

    List<CartItem> findByUserIdOrderById(UUID userId);

    Optional<CartItem> findByUserIdAndFigureId(UUID userId, Integer figureId);

    @Modifying(flushAutomatically = true)
    @Query("delete from CartItem c where c.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
