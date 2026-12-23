package be.superjoran.techstack.catalog;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;

import be.superjoran.techstack.TestcontainersConfiguration;
import be.superjoran.techstack.catalog.events.ProductCreated;
import be.superjoran.techstack.catalog.internal.CreateProductCommand;
import be.superjoran.techstack.catalog.internal.CreateProductHandler;
import be.superjoran.techstack.catalog.internal.ProductRepository;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bootstraps only the catalog module and proves that creating a product stores it and publishes
 * {@link ProductCreated} with the product's data and the initial stock.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class CreateProductScenarioTests {

    @Autowired
    CreateProductHandler createProduct;

    @Autowired
    ProductRepository products;

    @Test
    void publishesProductCreated(Scenario scenario) {
        scenario.stimulate(() -> createProduct.handle(
                        new CreateProductCommand("Created product", "desc", new BigDecimal("7.25"), 6)))
                .andWaitForEventOfType(ProductCreated.class)
                .matching(event -> event.name().equals("Created product"))
                .toArriveAndVerify((event, productId) -> {
                    assertThat(event.productId()).isEqualTo(productId);
                    assertThat(event.description()).isEqualTo("desc");
                    assertThat(event.price()).isEqualByComparingTo("7.25");
                    assertThat(event.initialStock()).isEqualTo(6);
                    assertThat(products.findById(productId)).get().satisfies(product -> {
                        assertThat(product.getName()).isEqualTo("Created product");
                        assertThat(product.getPrice()).isEqualByComparingTo("7.25");
                    });
                });
    }
}
