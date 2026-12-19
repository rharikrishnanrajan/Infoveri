package com.legaldms.dmsbackend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void definesJwtBearerSecuritySchemeAndGlobalSecurityRequirement() {
        OpenAPI openApi = new OpenApiConfig().infoveriOpenApi();

        assertThat(openApi.getInfo().getTitle()).contains("Infoveri");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("v1");

        SecurityScheme scheme = openApi.getComponents().getSecuritySchemes().get(OpenApiConfig.BEARER_SCHEME);
        assertThat(scheme).isNotNull();
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");

        assertThat(openApi.getSecurity())
                .extracting(requirement -> requirement.get(OpenApiConfig.BEARER_SCHEME))
                .containsExactlyInAnyOrderElementsOf(
                        openApi.getSecurity().stream().map(r -> r.get(OpenApiConfig.BEARER_SCHEME)).toList());
        assertThat(openApi.getSecurity()).hasSize(1);
        SecurityRequirement requirement = openApi.getSecurity().get(0);
        assertThat(requirement).containsKey(OpenApiConfig.BEARER_SCHEME);
    }
}
