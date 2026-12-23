package be.superjoran.techstack.orders.internal;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ProductStockRepository extends JpaRepository<ProductStock, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO orders.product_stock (id, name, price, stock, version)
            VALUES (:id, :name, :price, :stock, 0)
            ON CONFLICT (id) DO NOTHING""")
    int insertIfAbsent(UUID id, String name, BigDecimal price, int stock);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductStock p where p.id = :id")
    Optional<ProductStock> findByIdForUpdate(UUID id);
}
