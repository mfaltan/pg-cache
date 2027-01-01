package io.github.mfaltan.pgcache.perftest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Entry point for the pg-cache performance-test application.
 */
@SpringBootApplication
@EnableCaching
public class PerfTestApplication {

    /**
     * Starts the performance-test Spring Boot application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(PerfTestApplication.class, args);
    }
}