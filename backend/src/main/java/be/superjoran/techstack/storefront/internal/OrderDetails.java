package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Query result handed to the web layer. Built inside the read-only transaction of {@link OrderQueries},
 * so endpoints never touch (possibly detached) entities; OSIV is disabled.
 */
public record OrderDetails(UUID id, UUID productId, String productName, int quantity, BigDecimal total,
        Instant placedAt) {
}
