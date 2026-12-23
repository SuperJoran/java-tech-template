package be.superjoran.techstack.storefront;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;

import be.superjoran.techstack.EventPublications;
import be.superjoran.techstack.TestcontainersConfiguration;
import be.superjoran.techstack.orders.events.OrderPlaced;
import be.superjoran.techstack.storefront.internal.OrderDetails;
import be.superjoran.techstack.storefront.internal.OrderQueries;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bootstraps only the storefront module (the orders module is not there: the test publishes its events) and proves
 * that every {@link OrderPlaced} ends up in the orders read model exactly once.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class OrderProjectionScenarioTests {

    @Autowired
    OrderQueries queries;

    @Autowired
    DataSource dataSource;

    @Test
    void addsOrderOnceOnOrderPlaced(Scenario scenario) {
        var placedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var event = new OrderPlaced(UUID.randomUUID(), UUID.randomUUID(), "Projected product", 3,
                new BigDecimal("37.50"), placedAt);

        scenario.publish(event)
                .andWaitForStateChange(() -> ordersWithId(event.orderId()), count -> count > 0)
                .andVerify(count -> assertThat(queries.listOrders())
                        .filteredOn(order -> order.id().equals(event.orderId()))
                        .singleElement()
                        .satisfies(order -> {
                            assertThat(order.productId()).isEqualTo(event.productId());
                            assertThat(order.productName()).isEqualTo("Projected product");
                            assertThat(order.quantity()).isEqualTo(3);
                            assertThat(order.total()).isEqualByComparingTo("37.50");
                            assertThat(order.placedAt()).isEqualTo(placedAt);
                        }));

        // Redelivery: handled, still one order.
        var publications = new EventPublications(dataSource);
        scenario.publish(event)
                .andWaitForStateChange(() -> publications.pendingMentioning(event.orderId()), pending -> pending == 0)
                .andVerify(pending -> assertThat(ordersWithId(event.orderId())).isEqualTo(1));
    }

    private long ordersWithId(UUID orderId) {
        return queries.listOrders().stream().map(OrderDetails::id).filter(orderId::equals).count();
    }
}
