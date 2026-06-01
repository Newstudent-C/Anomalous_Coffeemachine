package com.coffee.anomaly;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Anomalous Coffee Machine Spring Boot Application.
 * Initializes the Spring context and starts the embedded web server.
 */
@SpringBootApplication
public class AnomalousCoffeeMachineApplication {
    public static void main(String[] args) {
        SpringApplication.run(AnomalousCoffeeMachineApplication.class, args);
    }
}
