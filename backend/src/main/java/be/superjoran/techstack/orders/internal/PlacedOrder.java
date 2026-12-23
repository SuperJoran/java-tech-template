package be.superjoran.techstack.orders.internal;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Result of {@link PlaceOrderCommand}: the new order's id and its total.
 */
public record PlacedOrder(UUID orderId, BigDecimal total) {
}
