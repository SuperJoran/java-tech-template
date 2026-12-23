package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Read model of a product with its current stock, maintained by {@link ProductProjector} from the catalog's
 * {@code ProductCreated} and the orders module's {@code StockChanged}. Only written through the conditional statements
 * in {@link ProductViewRepository}, read-only for everything else.
 * <p>
 * {@code version} is the orders module's stock version of the last applied event (0 = initial stock), not a JPA
 * {@code @Version}.
 */
@Entity
@Table(schema = "storefront", name = "product")
public class ProductView {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private long version;

    protected ProductView() {
        // JPA
    }

    ProductDetails toDetails() {
        return new ProductDetails(id, name, description, price, stock);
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

    public int getStock() {
        return stock;
    }

    public long getVersion() {
        return version;
    }
}
