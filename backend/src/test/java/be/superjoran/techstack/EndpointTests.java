package be.superjoran.techstack;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * End-to-end tests of the REPR endpoints against the generated contract.
 * Each test creates its own data: demo data only exists under the {@code local} profile, and tests stay independent of each other.
 * <p>
 * Commands and queries are served by different modules, so reads are eventually consistent: a new product only
 * becomes orderable once the orders module has processed its {@code ProductCreated} event, and only shows up in
 * the storefront (ListProducts, GetProduct) once the storefront has. The storefront's stock drops after
 * {@code StockChanged}, and an order is listed after {@code OrderPlaced}. Such tests wait with Awaitility instead of
 * sleeping.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EndpointTests {

    @Autowired
    MockMvcTester mvc;

    // ---------- catalog (CreateProduct) and storefront (ListProducts, GetProduct) ----------

    @Test
    void listsProducts() {
        var id = createProduct("Monitor arm", 45.0, 2);

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(mvc.get().uri("/api/products"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .bodyJson()
                .extractingPath("$.products[*].id").asArray().contains(id));
    }

    @Test
    void getsProduct() {
        var id = createProduct("Desk lamp", 19.99, 7);

        assertThat(getProductOnceVisible(id))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.name").isEqualTo("Desk lamp");
                    json.assertThat().extractingPath("$.price").isEqualTo(19.99);
                    json.assertThat().extractingPath("$.stock").isEqualTo(7);
                    json.assertThat().extractingPath("$.description").isEqualTo("");
                });
    }

    @Test
    void returnsProblemForUnknownProduct() {
        assertProblem(mvc.get().uri("/api/products/{id}", UUID.randomUUID()).exchange(), HttpStatus.NOT_FOUND);
    }

    @Test
    void returnsProblemForMalformedProductId() {
        assertProblem(mvc.get().uri("/api/products/not-a-uuid").exchange(), HttpStatus.BAD_REQUEST);
    }

    @Test
    void createsProduct() {
        var result = mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Webcam","description":"1080p","price":59.0,"stock":3}""")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.id").isNotNull();
        String id = JsonPath.read(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), "$.id");
        assertThat(result.getResponse().getHeader("Location")).endsWith("/api/products/" + id);
        // The Location points to the storefront, which has the product once it has processed ProductCreated.
        assertThat(getProductOnceVisible(id)).hasStatusOk();
    }

    @Test
    void rejectsInvalidProduct() {
        var result = mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"","price":-1,"stock":1}""")
                .exchange();

        assertProblem(result, HttpStatus.BAD_REQUEST);
    }

    // ---------- orders (PlaceOrder) and storefront (ListOrders) ----------

    @Test
    void placesOrder() {
        var productId = createProduct("Standing desk", 300.50, 4);

        var result = placeOrderOnceOrderable(productId, 2);

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.id").isNotNull();
                    json.assertThat().extractingPath("$.total").isEqualTo(601.0);
                });
        String orderId = JsonPath.read(
                new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), "$.id");
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(mvc.get().uri("/api/orders"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.orders[?(@.id == '%s')].productId".formatted(orderId))
                            .asArray().containsExactly(productId);
                    json.assertThat().extractingPath("$.orders[?(@.id == '%s')].productName".formatted(orderId))
                            .asArray().containsExactly("Standing desk");
                }));
    }

    @Test
    void lowersStorefrontStockAfterOrder() {
        var productId = createProduct("Footrest", 25.0, 6);

        assertThat(placeOrderOnceOrderable(productId, 4)).hasStatus(HttpStatus.CREATED);

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(mvc.get().uri("/api/products/{id}", productId))
                .bodyJson().extractingPath("$.stock").isEqualTo(2));
    }

    @Test
    void returnsProblemWhenOrderingUnknownProduct() {
        assertProblem(placeOrder(UUID.randomUUID().toString(), 1), HttpStatus.NOT_FOUND);
    }

    @Test
    void returnsProblemWhenStockIsInsufficient() {
        var productId = createProduct("Rare cable", 9.99, 1);

        assertProblem(placeOrderOnceOrderable(productId, 2), HttpStatus.CONFLICT);
        assertProblem(placeOrder(productId, 2), HttpStatus.CONFLICT); // nothing was taken from the stock
        assertThat(placeOrder(productId, 1)).hasStatus(HttpStatus.CREATED);
        assertProblem(placeOrder(productId, 1), HttpStatus.CONFLICT); // sold out
    }

    @Test
    void rejectsInvalidOrderQuantity() {
        var productId = createProduct("Pen", 1.0, 10);

        assertProblem(placeOrder(productId, 0), HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsMalformedOrderBody() {
        var result = mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not json")
                .exchange();

        assertProblem(result, HttpStatus.BAD_REQUEST);
    }

    @Test
    void listsOrders() {
        assertThat(mvc.get().uri("/api/orders"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.orders").asArray().isNotNull();
    }

    // ---------- helpers ----------

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    /**
     * Places the order as soon as the orders module knows the product (has processed {@code ProductCreated}): retries while the answer is
     * 404 (not orderable yet, nothing stored), then returns the first other result.
     */
    private MvcTestResult placeOrderOnceOrderable(String productId, int quantity) {
        return await().atMost(TIMEOUT)
                .until(() -> placeOrder(productId, quantity),
                        result -> result.getResponse().getStatus() != HttpStatus.NOT_FOUND.value());
    }

    /**
     * Gets the product as soon as the storefront has it: retries while the answer is 404, then returns the first
     * other result.
     */
    private MvcTestResult getProductOnceVisible(String productId) {
        return await().atMost(TIMEOUT)
                .until(() -> mvc.get().uri("/api/products/{id}", productId).exchange(),
                        result -> result.getResponse().getStatus() != HttpStatus.NOT_FOUND.value());
    }

    private MvcTestResult placeOrder(String productId, int quantity) {
        return mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"productId":"%s","quantity":%d}""".formatted(productId, quantity))
                .exchange();
    }

    private String createProduct(String name, double price, int stock) {
        var result = mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"%s","price":%s,"stock":%d}""".formatted(name, price, stock))
                .exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), "$.id");
    }

    private static void assertProblem(MvcTestResult result, HttpStatus status) {
        assertThat(result)
                .hasStatus(status)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.status").isEqualTo(status.value());
                    json.assertThat().extractingPath("$.title").isNotNull();
                });
    }
}
