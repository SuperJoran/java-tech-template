package be.superjoran.techstack.orders.internal;

import java.time.Clock;
import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import be.superjoran.techstack.orders.events.OrderPlaced;
import be.superjoran.techstack.orders.events.StockChanged;

/**
 * Command side: checks and lowers the stock, stores the order and publishes {@link OrderPlaced} and
 * {@link StockChanged}, all in one transaction (the event publication registry is the outbox). The product row is
 * locked while doing so, so concurrent orders cannot oversell it.
 */
@Service
public class PlaceOrderHandler {

    private final PurchaseOrderRepository orders;
    private final ProductStockRepository products;
    private final ApplicationEventPublisher events;
    private final Clock clock = Clock.systemUTC();

    PlaceOrderHandler(PurchaseOrderRepository orders, ProductStockRepository products,
            ApplicationEventPublisher events) {
        this.orders = orders;
        this.products = products;
        this.events = events;
    }

    @Transactional
    public PlacedOrder handle(PlaceOrderCommand command) {
        var product = products.findByIdForUpdate(command.productId())
                .orElseThrow(() -> new UnknownProductException(command.productId()));
        product.decreaseStock(command.quantity());
        var order = orders.save(new PurchaseOrder(
                product.getId(), product.getName(), command.quantity(), product.getPrice(), Instant.now(clock)));
        products.flush(); // increments the version that goes into StockChanged
        events.publishEvent(new OrderPlaced(order.getId(), order.getProductId(), order.getProductName(),
                order.getQuantity(), order.getTotal(), order.getPlacedAt()));
        events.publishEvent(new StockChanged(product.getId(), product.getStock(), product.getVersion()));
        return new PlacedOrder(order.getId(), order.getTotal());
    }
}
