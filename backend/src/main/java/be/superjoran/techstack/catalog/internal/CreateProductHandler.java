package be.superjoran.techstack.catalog.internal;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import be.superjoran.techstack.catalog.events.ProductCreated;

/**
 * Command side: stores a new product and publishes {@link ProductCreated} in the same transaction (the event
 * publication registry is the outbox). The orders module takes over the initial stock, the storefront shows the
 * product once it has processed the event.
 */
@Service
public class CreateProductHandler {

    private final ProductRepository products;
    private final ApplicationEventPublisher events;

    CreateProductHandler(ProductRepository products, ApplicationEventPublisher events) {
        this.products = products;
        this.events = events;
    }

    /**
     * @return the id of the new product
     */
    @Transactional
    public UUID handle(CreateProductCommand command) {
        var product = products.save(
                new Product(UUID.randomUUID(), command.name(), command.description(), command.price()));
        events.publishEvent(new ProductCreated(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), command.initialStock()));
        return product.getId();
    }
}
