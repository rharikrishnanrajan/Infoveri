package com.legaldms.dmsbackend.web;

import com.legaldms.dmsbackend.security.CorrelationIdFilter;
import com.legaldms.dmsbackend.service.RateLimitExceededException;
import com.legaldms.dmsbackend.web.dto.ErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void rateLimitReturns429WithRetryAfterAndRequestId() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "req-429");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        ResponseEntity<ErrorResponse> response =
                handler.handleRateLimit(new RateLimitExceededException(42), request);

        assertThat(response.getStatusCode().value()).isEqualTo(429);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
        ErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(429);
        assertThat(body.message()).isEqualTo("Too many requests. Try again later.");
        assertThat(body.path()).isEqualTo("/api/auth/login");
        assertThat(body.code()).isEqualTo("RATE_LIMIT_EXCEEDED");
        assertThat(body.requestId()).isEqualTo("req-429");
    }

    @Test
    void otherErrorsIncludeCurrentRequestIdWhenPresent() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "req-404");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases/missing");

        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(new jakarta.persistence.EntityNotFoundException("Case not found"), request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().requestId()).isEqualTo("req-404");
    }
}
