package be.superjoran.techstack.orders.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderPlaced(UUID orderId, UUID productId, String productName, int quantity, BigDecimal total,
        Instant placedAt) {
}
