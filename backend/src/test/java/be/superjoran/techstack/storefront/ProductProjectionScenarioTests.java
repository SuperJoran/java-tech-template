package be.superjoran.techstack.storefront;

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
import be.superjoran.techstack.orders.events.StockChanged;
import be.superjoran.techstack.storefront.internal.ProductQueries;
import be.superjoran.techstack.storefront.internal.ProductView;
import be.superjoran.techstack.storefront.internal.ProductViewRepository;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bootstraps only the storefront module (catalog and orders are not there: the test publishes their events) and
 * proves that {@code storefront.product} follows {@link ProductCreated} and {@link StockChanged}, ignoring duplicate
 * and out-of-order events.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class ProductProjectionScenarioTests {

    @Autowired
    ProductViewRepository products;

    @Autowired
    ProductQueries queries;

    @Autowired
    DataSource dataSource;

    @Test
    void addsProductWithInitialStockOnProductCreated(Scenario scenario) {
        UUID productId = UUID.randomUUID();

        scenario.publish(new ProductCreated(productId, "Projected product", "desc", new BigDecimal("12.50"), 8))
                .andWaitForStateChange(() -> products.findById(productId))
                .andVerify(product -> {
                    assertThat(product).get().returns(0L, ProductView::getVersion);
                    assertThat(queries.getProduct(productId)).satisfies(details -> {
                        assertThat(details.name()).isEqualTo("Projected product");
                        assertThat(details.description()).isEqualTo("desc");
                        assertThat(details.price()).isEqualByComparingTo("12.50");
                        assertThat(details.stock()).isEqualTo(8);
                    });
                });
    }

    @Test
    void appliesOnlyNewerStockChanges(Scenario scenario) {
        UUID productId = UUID.randomUUID();
        var publications = new EventPublications(dataSource);
        scenario.publish(new ProductCreated(productId, "Versioned product", null, new BigDecimal("3.00"), 10))
                .andWaitForStateChange(() -> products.findById(productId))
                .andVerify(product -> assertThat(product).isPresent());

        scenario.publish(new StockChanged(productId, 4, 2))
                .andWaitForStateChange(() -> stockOf(productId), stock -> stock == 4)
                .andVerify(stock -> assertThat(stock).isEqualTo(4));

        // Out of order: version 1 arrives after version 2.
        scenario.publish(new StockChanged(productId, 7, 1))
                .andWaitForStateChange(() -> publications.pendingMentioning(productId), pending -> pending == 0)
                .andVerify(pending -> assertThat(products.findById(productId)).get()
                        .returns(4, ProductView::getStock)
                        .returns(2L, ProductView::getVersion));

        // Duplicates: the same events again, including ProductCreated with its (older) initial stock.
        scenario.publish(new StockChanged(productId, 4, 2))
                .andWaitForStateChange(() -> publications.pendingMentioning(productId), pending -> pending == 0)
                .andVerify(pending -> assertThat(stockOf(productId)).isEqualTo(4));
        scenario.publish(new ProductCreated(productId, "Versioned product", null, new BigDecimal("3.00"), 10))
                .andWaitForStateChange(() -> publications.pendingMentioning(productId), pending -> pending == 0)
                .andVerify(pending -> assertThat(products.findById(productId)).get()
                        .returns(4, ProductView::getStock)
                        .returns(2L, ProductView::getVersion));
    }

    private int stockOf(UUID productId) {
        return products.findById(productId).map(ProductView::getStock).orElseThrow();
    }
}
