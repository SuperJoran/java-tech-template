package be.superjoran.techstack.storefront.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import be.superjoran.techstack.catalog.events.ProductCreated;
import be.superjoran.techstack.orders.events.StockChanged;

/**
 * Keeps {@code storefront.product} up to date: the product master data from the catalog, the current stock from the
 * orders module. Each listener runs asynchronously in its own transaction after the publisher's commit and is
 * idempotent: {@link ProductCreated} is only inserted once, and a {@link StockChanged} only applies when its version
 * is higher than the stored one, so redeliveries and out-of-order events are ignored.
 */
@Component
class ProductProjector {

    private static final Logger log = LoggerFactory.getLogger(ProductProjector.class);

    private final ProductViewRepository products;

    ProductProjector(ProductViewRepository products) {
        this.products = products;
    }

    @ApplicationModuleListener
    void on(ProductCreated event) {
        if (products.insertIfAbsent(event.productId(), event.name(), event.description(), event.price(),
                event.initialStock()) == 0) {
            log.debug("Ignored duplicate {}", event);
        }
    }

    @ApplicationModuleListener
    void on(StockChanged event) {
        if (products.updateStockIfNewer(event.productId(), event.stock(), event.version()) == 1) {
            return;
        }
        if (!products.existsById(event.productId())) {
            // Overtook its ProductCreated: fail, so the publication stays incomplete in the registry and can be
            // resubmitted once the product is known (it then still wins on version).
            throw new IllegalStateException(
                    "Product %s is not in the storefront yet, cannot apply %s".formatted(event.productId(), event));
        }
        log.debug("Ignored stale or duplicate {}", event);
    }
}
