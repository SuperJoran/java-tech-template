package be.superjoran.techstack.orders.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import be.superjoran.techstack.catalog.events.ProductCreated;

/**
 * Takes a new catalog product into the orders module's own {@code orders.product_stock} table, with the initial
 * stock from {@link ProductCreated}; from then on the orders module owns the stock. Runs asynchronously in its own
 * transaction after the catalog's commit, and is idempotent: a redelivered event changes nothing.
 * <p>
 * Eventually consistent: until this has run, the product cannot be ordered yet (404).
 */
@Component
class StockInitializer {

    private static final Logger log = LoggerFactory.getLogger(StockInitializer.class);

    private final ProductStockRepository products;

    StockInitializer(ProductStockRepository products) {
        this.products = products;
    }

    @ApplicationModuleListener
    void on(ProductCreated event) {
        if (products.insertIfAbsent(event.productId(), event.name(), event.price(), event.initialStock()) == 0) {
            log.debug("Ignored duplicate {}", event);
        }
    }
}
