package be.superjoran.techstack.orders;

import java.math.BigDecimal;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;

import be.superjoran.techstack.EventPublications;
import be.superjoran.techstack.TestcontainersConfiguration;
import be.superjoran.techstack.catalog.events.ProductCreated;
import be.superjoran.techstack.orders.internal.PlaceOrderCommand;
import be.superjoran.techstack.orders.internal.PlaceOrderHandler;
import be.superjoran.techstack.orders.internal.ProductStock;
import be.superjoran.techstack.orders.internal.ProductStockRepository;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bootstraps only the orders module (the catalog is not there: the test publishes its events) and proves that
 * {@link ProductCreated} adds the product with its initial stock, and that a redelivery changes nothing.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class StockInitializerScenarioTests {

    @Autowired
    ProductStockRepository products;

    @Autowired
    PlaceOrderHandler placeOrder;

    @Autowired
    DataSource dataSource;

    @Test
    void addsProductWithInitialStockOnProductCreated(Scenario scenario) {
        UUID productId = UUID.randomUUID();

        scenario.publish(new ProductCreated(productId, "Stocked product", "desc", new BigDecimal("12.50"), 8))
                .andWaitForStateChange(() -> products.findById(productId))
                .andVerify(product -> assertThat(product).get().satisfies(p -> {
                    assertThat(p.getName()).isEqualTo("Stocked product");
                    assertThat(p.getPrice()).isEqualByComparingTo("12.50");
                    assertThat(p.getStock()).isEqualTo(8);
                    assertThat(p.getVersion()).isZero();
                }));
    }

    @Test
    void ignoresRedeliveredProductCreated(Scenario scenario) {
        UUID productId = UUID.randomUUID();
        var event = new ProductCreated(productId, "Redelivered product", null, new BigDecimal("3.00"), 10);
        scenario.publish(event)
                .andWaitForStateChange(() -> products.findById(productId))
                .andVerify(product -> assertThat(product).isPresent());
        placeOrder.handle(new PlaceOrderCommand(productId, 4));

        // The same event again (as on resubmission from the registry): handled, but the lowered stock stays.
        var publications = new EventPublications(dataSource);
        scenario.publish(event)
                .andWaitForStateChange(() -> publications.pendingMentioning(productId), pending -> pending == 0)
                .andVerify(pending -> assertThat(products.findById(productId)).get()
                        .returns(6, ProductStock::getStock)
                        .returns(1L, ProductStock::getVersion));
    }
}
