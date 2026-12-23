package be.superjoran.techstack.catalog.events;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductCreated(UUID productId, String name, String description, BigDecimal price, int initialStock) {
}
