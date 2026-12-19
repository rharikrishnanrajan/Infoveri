package com.legaldms.dmsbackend.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void reusesSafeIncomingCorrelationIdInMdcAndResponseHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases");
        request.addHeader("X-Request-Id", "client-req-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcDuringChain = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) ->
                mdcDuringChain.set(MDC.get(CorrelationIdFilter.MDC_KEY)));

        assertThat(mdcDuringChain.get()).isEqualTo("client-req-123");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-req-123");
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void generatesNewCorrelationIdWhenHeaderMissingOrUnsafe() throws Exception {
        MockHttpServletRequest missing = new MockHttpServletRequest("GET", "/api/cases");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(missing, firstResponse, (req, res) -> { });
        String generated = firstResponse.getHeader("X-Request-Id");
        assertThat(generated).matches("[0-9a-f-]{36}");

        MockHttpServletRequest unsafe = new MockHttpServletRequest("GET", "/api/cases");
        unsafe.addHeader("X-Request-Id", "bad id with spaces\r\n");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(unsafe, secondResponse, (req, res) -> { });
        assertThat(secondResponse.getHeader("X-Request-Id"))
                .matches("[0-9a-f-]{36}")
                .isNotEqualTo("bad id with spaces\r\n");
    }

    @Test
    void restoresPreviousMdcValueAfterRequest() throws Exception {
        MDC.put(CorrelationIdFilter.MDC_KEY, "outer-id");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases");
        request.addHeader("X-Request-Id", "inner-id");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isEqualTo("outer-id");
    }
}
