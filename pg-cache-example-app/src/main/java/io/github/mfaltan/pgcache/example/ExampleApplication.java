package io.github.mfaltan.pgcache.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Entry point for the pg-cache example application.
 */
@SpringBootApplication
@EnableCaching
public class ExampleApplication {

    /**
     * Starts the example Spring Boot application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(ExampleApplication.class, args);
    }
}