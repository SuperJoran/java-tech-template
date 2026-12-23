package be.superjoran.techstack.catalog.internal;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import be.superjoran.techstack.catalog.events.ProductCreated;

@Service
public class CreateProductHandler {

    private final ProductRepository products;
    private final ApplicationEventPublisher events;

    CreateProductHandler(ProductRepository products, ApplicationEventPublisher events) {
        this.products = products;
        this.events = events;
    }

    @Transactional
    public UUID handle(CreateProductCommand command) {
        var product = products.save(
                new Product(UUID.randomUUID(), command.name(), command.description(), command.price()));
        events.publishEvent(new ProductCreated(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), command.initialStock()));
        return product.getId();
    }
}
