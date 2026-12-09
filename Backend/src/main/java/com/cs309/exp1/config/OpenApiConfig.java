package com.cs309.exp1.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenApiConfig
 * Configures the OpenAPI / Swagger documentation metadata for CyFeed.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cyFeedOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CyFeed REST API Documentation")
                        .description("COM S 309 CyFeed Application - API documentation for User Management, Campus Events, Group Discussions, and Chat.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("CyFeed Backend Team")
                                .email("syedhuss@iastate.edu")));
    }
}
