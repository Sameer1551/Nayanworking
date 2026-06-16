package com.nayaneyecare.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * OpenAPI/Swagger configuration.
 * Only active in dev and staging profiles — disabled in production.
 * Access Swagger UI at: /swagger-ui.html
 */
@Configuration
@Profile({"dev", "staging", "default"})
public class OpenApiConfig {

    @Bean
    public OpenAPI nayanOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Nayan Eye Care API")
                        .version("1.0.0")
                        .description("Backend API for Nayan Eye Care multi-tenant optical retail management system. "
                                + "Supports supplier isolation, inventory management, billing, and analytics.")
                        .contact(new Contact()
                                .name("Nayan Eye Care")
                                .email("support@nayaneyecare.com")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter your JWT token")));
    }
}
