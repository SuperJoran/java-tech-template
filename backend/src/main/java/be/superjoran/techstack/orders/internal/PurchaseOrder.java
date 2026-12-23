package be.superjoran.techstack.orders.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * An order for a single product. The product name and unit price are copied at order time, so the order stays as it
 * was placed. Other modules learn about it through {@code OrderPlaced}.
 */
@Entity
@Table(schema = "orders", name = "purchase_order")
public class PurchaseOrder {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID productId;

    @Column(nullable = false, length = 100)
    private String productName;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Instant placedAt;

    protected PurchaseOrder() {
        // JPA
    }

    PurchaseOrder(UUID productId, String productName, int quantity, BigDecimal unitPrice, Instant placedAt) {
        this.id = UUID.randomUUID();
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.total = unitPrice.multiply(BigDecimal.valueOf(quantity));
        this.placedAt = placedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }
}
