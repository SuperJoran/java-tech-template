package be.superjoran.techstack.catalog.internal;

import java.math.BigDecimal;

public record CreateProductCommand(String name, String description, BigDecimal price, int initialStock) {
}
