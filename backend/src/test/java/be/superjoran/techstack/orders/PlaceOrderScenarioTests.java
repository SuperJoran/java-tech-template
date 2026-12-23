package be.superjoran.techstack.orders;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.AssertablePublishedEvents;
import org.springframework.modulith.test.Scenario;

import be.superjoran.techstack.TestcontainersConfiguration;
import be.superjoran.techstack.catalog.events.ProductCreated;
import be.superjoran.techstack.orders.events.OrderPlaced;
import be.superjoran.techstack.orders.events.StockChanged;
import be.superjoran.techstack.orders.internal.InsufficientStockException;
import be.superjoran.techstack.orders.internal.PlaceOrderCommand;
import be.superjoran.techstack.orders.internal.PlaceOrderHandler;
import be.superjoran.techstack.orders.internal.PlacedOrder;
import be.superjoran.techstack.orders.internal.ProductStock;
import be.superjoran.techstack.orders.internal.ProductStockRepository;
import be.superjoran.techstack.orders.internal.PurchaseOrderRepository;
import be.superjoran.techstack.orders.internal.UnknownProductException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Bootstraps only the orders module and proves that placing an order checks and lowers the stock in the same
 * transaction as storing the order, publishes {@link OrderPlaced} and {@link StockChanged}, and never oversells.
 * The catalog is not involved: the test publishes its {@link ProductCreated}.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class PlaceOrderScenarioTests {

    @Autowired
    PlaceOrderHandler placeOrder;

    @Autowired
    ProductStockRepository products;

    @Autowired
    PurchaseOrderRepository orders;

    @Test
    void lowersStockAndPublishesOrderPlacedAndStockChanged(Scenario scenario, AssertablePublishedEvents events) {
        UUID productId = knownProduct(scenario, 10);

        scenario.stimulate(() -> placeOrder.handle(new PlaceOrderCommand(productId, 3)))
                .andWaitForEventOfType(OrderPlaced.class)
                .matching(event -> event.productId().equals(productId))
                .toArriveAndVerify((event, order) -> {
                    assertThat(order.total()).isEqualByComparingTo("37.50");
                    assertThat(event.orderId()).isEqualTo(order.orderId());
                    assertThat(event.productName()).isEqualTo("Scenario product");
                    assertThat(event.quantity()).isEqualTo(3);
                    assertThat(event.total()).isEqualByComparingTo("37.50");
                    assertThat(event.placedAt()).isNotNull();
                    assertThat(orders.existsById(order.orderId())).isTrue();
                    assertThat(products.findById(productId)).get()
                            .returns(7, ProductStock::getStock)
                            .returns(1L, ProductStock::getVersion);
                });
        assertThat(events).contains(StockChanged.class)
                .matching(event -> event.productId().equals(productId) && event.stock() == 7 && event.version() == 1);
    }

    @Test
    void rejectsUnknownProductWith404() {
        assertThatExceptionOfType(UnknownProductException.class)
                .isThrownBy(() -> placeOrder.handle(new PlaceOrderCommand(UUID.randomUUID(), 1)))
                .satisfies(e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void rejectsOrderAboveStockWith409AndChangesNothing(Scenario scenario, AssertablePublishedEvents events) {
        UUID productId = knownProduct(scenario, 2);
        long ordersBefore = orders.count();

        assertThatExceptionOfType(InsufficientStockException.class)
                .isThrownBy(() -> placeOrder.handle(new PlaceOrderCommand(productId, 3)))
                .satisfies(e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        assertThat(products.findById(productId)).get()
                .returns(2, ProductStock::getStock)
                .returns(0L, ProductStock::getVersion);
        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(events.ofType(OrderPlaced.class).matching(event -> event.productId().equals(productId))).isEmpty();
        assertThat(events.ofType(StockChanged.class).matching(event -> event.productId().equals(productId))).isEmpty();
    }

    /** The row lock serializes concurrent orders of one product: exactly the stock gets sold, never more. */
    @Test
    void neverOversellsUnderConcurrentOrders(Scenario scenario) throws InterruptedException {
        UUID productId = knownProduct(scenario, 5);
        Callable<PlacedOrder> orderOne = () -> placeOrder.handle(new PlaceOrderCommand(productId, 1));

        List<Future<PlacedOrder>> results = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 8; i++) {
                results.add(executor.submit(orderOne));
            }
        }

        int placed = 0;
        int rejected = 0;
        for (Future<PlacedOrder> result : results) {
            try {
                result.get();
                placed++;
            } catch (ExecutionException e) {
                assertThat(e.getCause()).isInstanceOf(InsufficientStockException.class);
                rejected++;
            }
        }
        assertThat(placed).isEqualTo(5);
        assertThat(rejected).isEqualTo(3);
        assertThat(products.findById(productId)).get()
                .returns(0, ProductStock::getStock)
                .returns(5L, ProductStock::getVersion);
    }

    /** Adds the product the way production does: through the catalog's event. */
    private UUID knownProduct(Scenario scenario, int stock) {
        UUID productId = UUID.randomUUID();
        scenario.publish(new ProductCreated(productId, "Scenario product", null, new BigDecimal("12.50"), stock))
                .andWaitForStateChange(() -> products.findById(productId))
                .andVerify(product -> assertThat(product).isPresent());
        return productId;
    }
}
