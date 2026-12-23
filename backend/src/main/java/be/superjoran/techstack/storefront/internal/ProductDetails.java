package be.superjoran.techstack.storefront.internal;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductDetails(UUID id, String name, String description, BigDecimal price, int stock) {
}
