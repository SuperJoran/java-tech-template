package be.superjoran.techstack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point. Every direct subpackage is a Spring Modulith application module: {@code catalog} (product master
 * data), {@code orders} (orders and stock), {@code storefront} (the read side) and the generated, OPEN {@code api}
 * contract module. Dependencies only point one way: storefront -&gt; orders -&gt; catalog (and
 * storefront -&gt; catalog), each through the publisher's {@code events} named interface.
 * {@code @EnableAsync}: the {@code @ApplicationModuleListener}s run asynchronously after commit.
 */
@EnableAsync
@SpringBootApplication
public class TechStackApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechStackApplication.class, args);
    }
}
