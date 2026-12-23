package be.superjoran.techstack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class TechStackApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechStackApplication.class, args);
    }
}
