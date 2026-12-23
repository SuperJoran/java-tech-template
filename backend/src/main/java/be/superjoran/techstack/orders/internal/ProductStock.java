package be.superjoran.techstack.orders.internal;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(schema = "orders", name = "product_stock")
public class ProductStock {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Version
    private long version;

    protected ProductStock() {
    }

    boolean hasStock(int quantity) {
        return stock >= quantity;
    }

    void decreaseStock(int quantity) {
        if (!hasStock(quantity)) {
            throw new InsufficientStockException(id, quantity, stock);
        }
        stock -= quantity;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public long getVersion() {
        return version;
    }
}
