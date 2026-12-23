package be.superjoran.techstack;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real PostgreSQL for tests and for {@link TestTechStackApplication}; {@code @ServiceConnection}
 * points the datasource (and so Flyway) at it.
 * <p>
 * The container is a JVM-wide singleton: every test context that imports this configuration
 * ({@code @SpringBootTest}s and the narrower {@code @ApplicationModuleTest}s) shares one database.
 * Tests therefore create their own data instead of relying on an empty database.
 * Spring would close the container together with each context (it is {@link AutoCloseable}), so
 * {@code close()} is a no-op; Ryuk cleans up after the JVM.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:18-alpine");

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(POSTGRES_IMAGE) {

        @Override
        public void close() {
            // Shared by all cached test contexts: closing the first context must not stop the database
            // under the others. Testcontainers' Ryuk removes the container when the JVM exits.
        }
    };

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
