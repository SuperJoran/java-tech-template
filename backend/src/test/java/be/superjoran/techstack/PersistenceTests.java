package be.superjoran.techstack;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import be.superjoran.techstack.catalog.internal.CreateProductCommand;
import be.superjoran.techstack.catalog.internal.CreateProductHandler;
import be.superjoran.techstack.orders.internal.PlaceOrderCommand;
import be.superjoran.techstack.orders.internal.PlaceOrderHandler;
import be.superjoran.techstack.orders.internal.UnknownProductException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * PostgreSQL specifics: Flyway owns the schema (Hibernate only validates it, which already happens
 * at context start) and the Spring Modulith event publication registry persists publications in the
 * migrated {@code public.event_publication} table and deletes them once completed (completion-mode delete).
 * The full event flow across the three modules ends with the orders module's stock and the storefront in sync.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PersistenceTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Autowired
    Flyway flyway;

    @Autowired
    DataSource dataSource;

    @Autowired
    CreateProductHandler createProduct;

    @Autowired
    PlaceOrderHandler placeOrder;

    @Test
    void runsOnPostgresWithAllMigrationsApplied() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }
        assertThat(flyway.info().all())
                .extracting(info -> info.getVersion().getVersion())
                .containsExactly("001", "002", "003", "004");
        assertThat(flyway.info().all())
                .extracting(info -> info.getDescription())
                .containsExactly("create catalog schema", "create orders schema", "create modulith event publication",
                        "create storefront schema");
        assertThat(flyway.info().all())
                .allSatisfy(info -> assertThat(info.getState()).isEqualTo(MigrationState.SUCCESS));
    }

    @Test
    void deletesCompletedEventPublicationsFromRegistry() {
        UUID productId = createProduct.handle(
                new CreateProductCommand("Registry product", null, new BigDecimal("3.00"), 5));
        // ProductCreated -> orders and storefront (eventually), then OrderPlaced and StockChanged -> storefront.
        var order = await().atMost(TIMEOUT).ignoreException(UnknownProductException.class)
                .until(() -> placeOrder.handle(new PlaceOrderCommand(productId, 1)), placed -> true);
        var publications = new EventPublications(dataSource);

        await().atMost(TIMEOUT).untilAsserted(() -> {
            assertThat(publications.pendingMentioning(productId)).isZero();
            assertThat(publications.pendingMentioning(order.orderId())).isZero();
        });
    }

    @Test
    void keepsOrdersStockAndStorefrontInSync() {
        UUID productId = createProduct.handle(
                new CreateProductCommand("Synced product", null, new BigDecimal("4.00"), 9));
        var order = await().atMost(TIMEOUT).ignoreException(UnknownProductException.class)
                .until(() -> placeOrder.handle(new PlaceOrderCommand(productId, 4)), placed -> true);
        var jdbc = JdbcClient.create(dataSource);

        await().atMost(TIMEOUT).untilAsserted(() -> {
            assertThat(jdbc.sql("""
                            SELECT o.stock || '/' || o.version || ' ' || s.stock || '/' || s.version
                            FROM orders.product_stock o JOIN storefront.product s ON s.id = o.id
                            WHERE o.id = :id""")
                    .param("id", productId)
                    .query(String.class)
                    .single()).isEqualTo("5/1 5/1");
            assertThat(jdbc.sql("SELECT count(*) FROM storefront.purchase_order WHERE id = :id")
                    .param("id", order.orderId())
                    .query(Long.class)
                    .single()).isEqualTo(1);
        });
    }
}
