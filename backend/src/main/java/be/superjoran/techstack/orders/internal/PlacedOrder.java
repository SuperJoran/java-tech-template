package be.superjoran.techstack.orders.internal;

import java.math.BigDecimal;
import java.util.UUID;

public record PlacedOrder(UUID orderId, BigDecimal total) {
}
