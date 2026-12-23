package be.superjoran.techstack.orders.internal;

import java.util.UUID;

/**
 * Command: order {@code quantity} items of a product. Handled by {@link PlaceOrderHandler}.
 */
public record PlaceOrderCommand(UUID productId, int quantity) {
}
