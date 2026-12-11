package com.example.booking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// FE ghép API qua Swagger UI (/swagger-ui.html) và OpenAPI JSON (/v3/api-docs).
// Scheme "adminBasicAuth" cho phép test trực tiếp /api/admin/** trong Swagger UI
// bằng username/password Basic Auth (xem AdminSecurityConfig).
@Configuration
public class OpenApiConfig {

    private static final String ADMIN_BASIC_AUTH = "adminBasicAuth";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("DemoTravel API")
                        .description("API cho website tour du lịch DemoTravel")
                        .version("v1"))
                .components(new Components()
                        .addSecuritySchemes(ADMIN_BASIC_AUTH,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")));
    }
}
