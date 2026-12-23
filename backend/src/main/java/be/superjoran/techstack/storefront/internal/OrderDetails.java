package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderDetails(UUID id, UUID productId, String productName, int quantity, BigDecimal total,
        Instant placedAt) {
}
