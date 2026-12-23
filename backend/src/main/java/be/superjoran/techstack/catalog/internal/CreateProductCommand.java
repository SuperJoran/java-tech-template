package be.superjoran.techstack.catalog.internal;

import java.math.BigDecimal;

/**
 * Command: add a product to the catalog. Handled by {@link CreateProductHandler}. {@code initialStock} is not stored
 * by the catalog; it is handed to the orders module (the owner of the stock) through {@code ProductCreated}.
 */
public record CreateProductCommand(String name, String description, BigDecimal price, int initialStock) {
}
