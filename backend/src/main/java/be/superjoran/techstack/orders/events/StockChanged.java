package be.superjoran.techstack.orders.events;

import java.util.UUID;

/**
 * Published by the orders module after the stock of a product has changed. Carries the new stock (not a delta) and
 * the stock's version after the change (the version is 0 right after {@code ProductCreated}), so consumers can
 * ignore duplicate and out-of-order events by only applying a higher version.
 */
public record StockChanged(UUID productId, int stock, long version) {
}
