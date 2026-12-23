package be.superjoran.techstack.catalog.events;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Published by the catalog module after a product has been stored. The catalog does not keep track of the stock:
 * {@code initialStock} is only the stock the product starts with. The orders module takes it over from here (and
 * owns the stock from then on); the storefront shows it until the first {@code StockChanged}.
 */
public record ProductCreated(UUID productId, String name, String description, BigDecimal price, int initialStock) {
}
