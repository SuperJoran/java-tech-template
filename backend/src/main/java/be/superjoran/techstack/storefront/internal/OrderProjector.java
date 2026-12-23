package be.superjoran.techstack.storefront.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import be.superjoran.techstack.orders.events.OrderPlaced;

/**
 * Adds every placed order to {@code storefront.purchase_order}. Runs asynchronously in its own transaction after the
 * orders module's commit, and is idempotent: an order id is only inserted once.
 */
@Component
class OrderProjector {

    private static final Logger log = LoggerFactory.getLogger(OrderProjector.class);

    private final OrderViewRepository orders;

    OrderProjector(OrderViewRepository orders) {
        this.orders = orders;
    }

    @ApplicationModuleListener
    void on(OrderPlaced event) {
        if (orders.insertIfAbsent(event.orderId(), event.productId(), event.productName(), event.quantity(),
                event.total(), event.placedAt()) == 0) {
            log.debug("Ignored duplicate {}", event);
        }
    }
}
