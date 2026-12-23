package be.superjoran.techstack.orders.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import be.superjoran.techstack.catalog.events.ProductCreated;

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
