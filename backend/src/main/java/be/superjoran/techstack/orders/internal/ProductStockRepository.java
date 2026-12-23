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

    /**
     * Adds the product with its initial stock at version 0. A single statement that does nothing when the product is
     * already known, so a redelivered {@code ProductCreated} never resets a stock that has been lowered since.
     *
     * @return the number of rows written (0 = duplicate event)
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO orders.product_stock (id, name, price, stock, version)
            VALUES (:id, :name, :price, :stock, 0)
            ON CONFLICT (id) DO NOTHING""")
    int insertIfAbsent(UUID id, String name, BigDecimal price, int stock);

    /**
     * Loads the product with a row lock ({@code SELECT ... FOR UPDATE}): concurrent orders of the same product check
     * and lower the stock one after the other, so the stock can never be oversold.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductStock p where p.id = :id")
    Optional<ProductStock> findByIdForUpdate(UUID id);
}
