package be.superjoran.techstack.storefront.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import be.superjoran.techstack.catalog.events.ProductCreated;
import be.superjoran.techstack.orders.events.StockChanged;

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
            throw new IllegalStateException(
                    "Product %s is not in the storefront yet, cannot apply %s".formatted(event.productId(), event));
        }
        log.debug("Ignored stale or duplicate {}", event);
    }
}
