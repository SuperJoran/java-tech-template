package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Query result handed to the web layer. Built inside the read-only transaction of {@link ProductQueries},
 * so endpoints never touch (possibly detached) entities; OSIV is disabled.
 */
public record ProductDetails(UUID id, String name, String description, BigDecimal price, int stock) {
}
