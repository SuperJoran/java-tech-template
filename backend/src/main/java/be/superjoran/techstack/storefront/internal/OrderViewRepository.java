package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface OrderViewRepository extends JpaRepository<OrderView, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO storefront.purchase_order (id, product_id, product_name, quantity, total, placed_at)
            VALUES (:id, :productId, :productName, :quantity, :total, :placedAt)
            ON CONFLICT (id) DO NOTHING""")
    int insertIfAbsent(UUID id, UUID productId, String productName, int quantity, BigDecimal total, Instant placedAt);
}
