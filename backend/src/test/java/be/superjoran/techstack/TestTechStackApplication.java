package be.superjoran.techstack;

import java.util.Arrays;
import java.util.stream.Stream;

import org.springframework.boot.SpringApplication;

public class TestTechStackApplication {

    public static void main(String[] args) {
        String[] arguments = Stream.concat(Stream.of("--spring.docker.compose.enabled=false"), Arrays.stream(args))
                .toArray(String[]::new);
        SpringApplication.from(TechStackApplication::main)
                .with(TestcontainersConfiguration.class)
                .withAdditionalProfiles("local")
                .run(arguments);
    }
}
