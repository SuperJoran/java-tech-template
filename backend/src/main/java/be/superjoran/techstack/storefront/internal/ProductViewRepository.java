package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProductViewRepository extends JpaRepository<ProductView, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO storefront.product (id, name, description, price, stock, version)
            VALUES (:id, :name, :description, :price, :stock, 0)
            ON CONFLICT (id) DO NOTHING""")
    int insertIfAbsent(UUID id, String name, String description, BigDecimal price, int stock);

    @Modifying
    @Query(nativeQuery = true, value = """
            UPDATE storefront.product SET stock = :stock, version = :version
            WHERE id = :id AND version < :version""")
    int updateStockIfNewer(UUID id, int stock, long version);
}
