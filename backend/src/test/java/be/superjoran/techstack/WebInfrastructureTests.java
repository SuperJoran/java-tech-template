package be.superjoran.techstack;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WebInfrastructureTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void servesSharedOpenApiSpec() {
        assertThat(mvc.get().uri("/openapi.yaml"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith("application/yaml")
                .bodyText().contains("openapi: 3.0.3");
    }

    @Test
    void forwardsRootToIndex() {
        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .hasForwardedUrl("index.html");
    }

    @Test
    void fallsBackToIndexForClientRoutes() {
        assertThat(mvc.get().uri("/orders/history"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_HTML)
                .bodyText().contains("spa-test-index");
    }

    @Test
    void doesNotFallBackForMissingFiles() {
        assertThat(mvc.get().uri("/assets/missing.js")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void doesNotFallBackForUnknownApiOrActuatorRoutes() {
        assertThat(mvc.get().uri("/api/unknown")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.get().uri("/actuator/unknown")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void exposesHealth() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("UP");
    }

    @Test
    void servesSwaggerUi() {
        assertThat(mvc.get().uri("/swagger-ui/index.html")).hasStatusOk();
        assertThat(mvc.get().uri("/v3/api-docs/swagger-config"))
                .hasStatusOk()
                .bodyText().contains("/openapi.yaml");
    }
}
