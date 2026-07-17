package com.firstclub.membership.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI is served at /swagger-ui.html, raw spec at /v3/api-docs.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI membershipOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FirstClub Membership Program API")
                        .description("Subscription-based membership program with configurable tiers and benefits.")
                        .version("1.0.0")
                        .contact(new Contact().name("FirstClub Backend")));
    }
}
