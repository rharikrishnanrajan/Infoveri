package com.legaldms.dmsbackend.web;

import com.legaldms.dmsbackend.security.CorrelationIdFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityErrorWriterTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void writesJsonErrorWithOptionalCode() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorWriter.write(response, 403, "Forbidden", "Legal acceptance required",
                "/api/cases", "LEGAL_ACCEPTANCE_REQUIRED");

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString())
                .contains("\"status\":403")
                .contains("\"error\":\"Forbidden\"")
                .contains("\"message\":\"Legal acceptance required\"")
                .contains("\"path\":\"/api/cases\"")
                .contains("\"code\":\"LEGAL_ACCEPTANCE_REQUIRED\"")
                .contains("\"timestamp\":");
    }

    @Test
    void writesJsonErrorWithoutCodeWhenNull() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorWriter.write(response, 401, "Unauthorized", "Authentication required",
                "/api/auth/me", null);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString())
                .contains("\"status\":401")
                .doesNotContain("\"code\"")
                .doesNotContain("\"requestId\"");
    }

    @Test
    void includesCurrentRequestIdWhenCorrelationFilterPopulatedMdc() throws Exception {
        MDC.put(CorrelationIdFilter.MDC_KEY, "req-abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityErrorWriter.write(response, 403, "Forbidden", "Access denied", "/api/cases", null);

        assertThat(response.getContentAsString()).contains("\"requestId\":\"req-abc\"");
    }
}
