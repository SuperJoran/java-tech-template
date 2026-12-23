package be.superjoran.techstack.orders.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published by the orders module after an order has been stored (and the stock lowered). Carries everything a read
 * model needs to show the order, so consumers never have to ask the orders module for it.
 */
public record OrderPlaced(UUID orderId, UUID productId, String productName, int quantity, BigDecimal total,
        Instant placedAt) {
}
