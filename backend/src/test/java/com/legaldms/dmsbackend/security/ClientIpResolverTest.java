package com.legaldms.dmsbackend.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    @Test
    void acceptsValidIpv4AndIpv6Values() {
        assertThat(ClientIpResolver.sanitize("127.0.0.1")).isEqualTo("127.0.0.1");
        assertThat(ClientIpResolver.sanitize(" 10.1.2.3 ")).isEqualTo("10.1.2.3");
        assertThat(ClientIpResolver.sanitize("10.1.2.3:54321")).isEqualTo("10.1.2.3");
        assertThat(ClientIpResolver.sanitize("[2001:db8::1]:443")).isEqualTo("2001:db8:0:0:0:0:0:1");
    }

    @Test
    void rejectsMissingOrNonIpValuesSoAuditInsertCannotFail() {
        assertThat(ClientIpResolver.sanitize(null)).isNull();
        assertThat(ClientIpResolver.sanitize("")).isNull();
        assertThat(ClientIpResolver.sanitize("unknown")).isNull();
        assertThat(ClientIpResolver.sanitize("not-an-ip; DROP TABLE users")).isNull();
        assertThat(ClientIpResolver.sanitize("999.999.999.999")).isNull();
    }

    @Test
    void resolveUsesFirstValidForwardedForEntryThenFallsBackToRemoteAddress() {
        MockHttpServletRequest forwarded = new MockHttpServletRequest();
        forwarded.addHeader("X-Forwarded-For", "unknown, 203.0.113.7");
        forwarded.setRemoteAddr("10.0.0.5");
        assertThat(ClientIpResolver.resolve(forwarded)).isEqualTo("10.0.0.5");

        MockHttpServletRequest validForwarded = new MockHttpServletRequest();
        validForwarded.addHeader("X-Forwarded-For", "203.0.113.7, 10.0.0.1");
        validForwarded.setRemoteAddr("10.0.0.5");
        assertThat(ClientIpResolver.resolve(validForwarded)).isEqualTo("203.0.113.7");

        MockHttpServletRequest remoteOnly = new MockHttpServletRequest();
        remoteOnly.setRemoteAddr("198.51.100.9");
        assertThat(ClientIpResolver.resolve(remoteOnly)).isEqualTo("198.51.100.9");
    }
}
