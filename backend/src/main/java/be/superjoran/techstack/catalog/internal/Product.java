package be.superjoran.techstack.catalog.internal;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Product master data, the write side of the catalog. The catalog does not keep track of the stock: that is owned by
 * the orders module, which receives the initial stock through {@code ProductCreated}.
 */
@Entity
@Table(schema = "catalog", name = "product")
public class Product {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    /**
     * Optimistic-locking version: {@code null} until persisted (Spring Data's "is new" check, so saving a new
     * product with an assigned id is a plain insert), then incremented on every flushed change.
     */
    @Version
    private Long version;

    protected Product() {
        // JPA
    }

    public Product(UUID id, String name, String description, BigDecimal price) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
