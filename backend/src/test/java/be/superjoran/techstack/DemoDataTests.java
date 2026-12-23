package be.superjoran.techstack;

import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Demo data ({@code db/demo-data/R__demo_data.sql}) is only loaded with the {@code local} profile.
 * This is the only test that looks at demo data; all other tests create their own.
 */
class DemoDataTests {

    private static final List<String> DEMO_PRODUCT_IDS = List.of(
            "00000000-0000-0000-0000-000000000001", "00000000-0000-0000-0000-000000000002",
            "00000000-0000-0000-0000-000000000003", "00000000-0000-0000-0000-000000000004",
            "00000000-0000-0000-0000-000000000005");

    private static List<String> demoProductIdsIn(DataSource dataSource) {
        return JdbcClient.create(dataSource)
                .sql("SELECT id::text FROM catalog.product WHERE id::text IN (:ids)")
                .param("ids", DEMO_PRODUCT_IDS)
                .query(String.class)
                .list();
    }

    /**
     * Runs on its own database: the shared {@link TestcontainersConfiguration} database must stay free of demo
     * data (and of the applied repeatable migration, which Flyway would report as missing without {@code local}).
     */
    @Nested
    @SpringBootTest
    @ActiveProfiles("local")
    @Import(WithLocalProfile.DedicatedPostgres.class)
    class WithLocalProfile {

        @Autowired
        DataSource dataSource;

        @Test
        void loadsDemoData() {
            assertThat(demoProductIdsIn(dataSource)).containsExactlyInAnyOrderElementsOf(DEMO_PRODUCT_IDS);
        }

        /**
         * SQL inserts publish no events, so the script seeds every module as the events would have: the same
         * products in catalog, orders and storefront, the same stock and version in orders and storefront.
         */
        @Test
        void seedsProductsConsistentlyAcrossModules() {
            var mismatches = JdbcClient.create(dataSource).sql("""
                            SELECT c.id::text FROM catalog.product c
                            LEFT JOIN orders.product_stock o ON o.id = c.id
                            LEFT JOIN storefront.product s ON s.id = c.id
                            WHERE c.id::text IN (:ids)
                              AND (o.id IS NULL OR s.id IS NULL
                                   OR (o.name, o.price) IS DISTINCT FROM (c.name, c.price)
                                   OR (s.name, s.description, s.price) IS DISTINCT FROM (c.name, c.description, c.price)
                                   OR (s.stock, s.version) IS DISTINCT FROM (o.stock, o.version))""")
                    .param("ids", DEMO_PRODUCT_IDS)
                    .query(String.class)
                    .list();

            assertThat(mismatches).isEmpty();
        }

        /** The demo orders are in orders and in the storefront, identical. */
        @Test
        void seedsOrdersConsistentlyAcrossModules() {
            var jdbc = JdbcClient.create(dataSource);
            var orders = jdbc.sql("""
                            SELECT id || ' ' || product_id || ' ' || product_name || ' ' || quantity || ' ' || total
                                   || ' ' || placed_at FROM orders.purchase_order ORDER BY id""")
                    .query(String.class)
                    .list();
            var storefrontOrders = jdbc.sql("""
                            SELECT id || ' ' || product_id || ' ' || product_name || ' ' || quantity || ' ' || total
                                   || ' ' || placed_at FROM storefront.purchase_order ORDER BY id""")
                    .query(String.class)
                    .list();

            assertThat(orders).isNotEmpty().isEqualTo(storefrontOrders);
        }

        @TestConfiguration(proxyBeanMethods = false)
        static class DedicatedPostgres {

            @Bean
            @ServiceConnection
            PostgreSQLContainer demoDataPostgresContainer() {
                return new PostgreSQLContainer(TestcontainersConfiguration.POSTGRES_IMAGE);
            }
        }
    }

    @Nested
    @SpringBootTest
    @Import(TestcontainersConfiguration.class)
    class WithoutProfile {

        @Autowired
        DataSource dataSource;

        @Test
        void loadsNoDemoData() {
            assertThat(demoProductIdsIn(dataSource)).isEmpty();
        }
    }
}
