package com.commerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Commerce Platform REST API")
                        .version("1.0.0")
                        .description("Modern Spring Boot REST API migrated from legacy monolith architecture")
                        .contact(new Contact().name("Commerce Team").email("dev@commerce.local"))
                        .license(new License().name("Apache 2.0")));
    }
}
