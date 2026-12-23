package be.superjoran.techstack.orders.internal;

import java.util.UUID;

public record PlaceOrderCommand(UUID productId, int quantity) {
}
