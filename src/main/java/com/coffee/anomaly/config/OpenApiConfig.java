package com.coffee.anomaly.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for OpenAPI (Swagger) documentation generation.
 * Customizes the API metadata (title, version, description) displayed in Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Configures the OpenAPI document with global settings.
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Anomalous Coffee Machine API")
                        .version("1.0.0")
                        .description("SCP-inspired anomalous vending machine. Users discover 100 real-world substances with surprising facts.")
                        .contact(new Contact()
                                .name("Anomalous Coffee Machine Team")));
    }
}
