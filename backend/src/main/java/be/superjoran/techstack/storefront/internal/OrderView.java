package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Read model of a placed order, maintained by {@link OrderProjector} from the orders module's {@code OrderPlaced}.
 * Read-only for everything else.
 */
@Entity
@Table(schema = "storefront", name = "purchase_order")
public class OrderView {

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

    protected OrderView() {
        // JPA
    }

    OrderDetails toDetails() {
        return new OrderDetails(id, productId, productName, quantity, total, placedAt);
    }
}
