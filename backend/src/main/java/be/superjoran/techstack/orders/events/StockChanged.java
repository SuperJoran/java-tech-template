package be.superjoran.techstack.orders.events;

import java.util.UUID;

public record StockChanged(UUID productId, int stock, long version) {
}
