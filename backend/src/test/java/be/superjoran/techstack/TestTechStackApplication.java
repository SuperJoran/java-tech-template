package be.superjoran.techstack;

import java.util.Arrays;
import java.util.stream.Stream;

import org.springframework.boot.SpringApplication;

/**
 * Runs the application against a Testcontainers PostgreSQL instead of {@code ../compose.yaml}
 * (start it from the IDE, or with {@code ./mvnw spring-boot:test-run}), with the {@code local}
 * profile so the demo data is loaded.
 */
public class TestTechStackApplication {

    public static void main(String[] args) {
        // The container replaces Docker Compose here, so do not start ../compose.yaml as well.
        String[] arguments = Stream.concat(Stream.of("--spring.docker.compose.enabled=false"), Arrays.stream(args))
                .toArray(String[]::new);
        SpringApplication.from(TechStackApplication::main)
                .with(TestcontainersConfiguration.class)
                .withAdditionalProfiles("local")
                .run(arguments);
    }
}
