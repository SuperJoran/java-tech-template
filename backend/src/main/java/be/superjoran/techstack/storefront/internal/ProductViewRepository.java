package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * The writes are single conditional statements, so duplicate, out-of-order and concurrently delivered events can
 * never overwrite newer state.
 */
public interface ProductViewRepository extends JpaRepository<ProductView, UUID> {

    /**
     * Adds the product with its initial stock at version 0; does nothing when it is already there.
     *
     * @return the number of rows written (0 = duplicate event)
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO storefront.product (id, name, description, price, stock, version)
            VALUES (:id, :name, :description, :price, :stock, 0)
            ON CONFLICT (id) DO NOTHING""")
    int insertIfAbsent(UUID id, String name, String description, BigDecimal price, int stock);

    /**
     * @return the number of rows written (0 = unknown product, or a stale or duplicate event)
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            UPDATE storefront.product SET stock = :stock, version = :version
            WHERE id = :id AND version < :version""")
    int updateStockIfNewer(UUID id, int stock, long version);
}
