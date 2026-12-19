package com.legaldms.dmsbackend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata and the HTTP bearer (JWT) security scheme used by Swagger
 * UI. Disabled together with the springdoc endpoints when
 * {@code app.swagger.enabled=false}.
 */
@Configuration
@ConditionalOnProperty(name = "app.swagger.enabled", havingValue = "true", matchIfMissing = true)
public class OpenApiConfig {

    public static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI infoveriOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Infoveri Document Management API")
                        .version("v1")
                        .description("Secure legal document management API. All endpoints except "
                                + "/api/auth/*, /api/legal/* and /actuator/health require a JWT bearer token."))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT from POST /api/auth/login. Paste only the token value.")));
    }
}
