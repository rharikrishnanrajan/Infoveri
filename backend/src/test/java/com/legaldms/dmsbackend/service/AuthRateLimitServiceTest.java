package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.security.InMemoryRateLimiter;
import com.legaldms.dmsbackend.security.RateLimiter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthRateLimitServiceTest {

    @Test
    void loginBlocksIdentifierAcrossDifferentIpsAfterIdentifierLimit() {
        AuthRateLimitService service = new AuthRateLimitService(new InMemoryRateLimiter());
        for (int i = 0; i < AuthRateLimitService.LOGIN_IDENTIFIER_LIMIT; i++) {
            service.checkLogin("10.0.0." + i, i == 0 ? "Alice@Example.test" : " alice@example.test ");
        }

        assertThatThrownBy(() -> service.checkLogin("10.0.0.200", "alice@example.test"))
                .isInstanceOf(RateLimitExceededException.class)
                .satisfies(ex -> assertThat(((RateLimitExceededException) ex).getRetryAfterSeconds())
                        .isPositive());
    }

    @Test
    void loginBlocksIpAcrossDifferentIdentifiersAfterIpLimit() {
        AuthRateLimitService service = new AuthRateLimitService(new InMemoryRateLimiter());
        for (int i = 0; i < AuthRateLimitService.LOGIN_IP_LIMIT; i++) {
            service.checkLogin("198.51.100.7", "user" + i + "@example.test");
        }

        assertThatThrownBy(() -> service.checkLogin("198.51.100.7", "another@example.test"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void forgotPasswordBlocksByIpEvenForUnknownEmails() {
        AuthRateLimitService service = new AuthRateLimitService(new InMemoryRateLimiter());
        for (int i = 0; i < AuthRateLimitService.FORGOT_PASSWORD_IP_LIMIT; i++) {
            service.checkForgotPassword("203.0.113.9", "nobody" + i + "@example.test");
        }

        assertThatThrownBy(() -> service.checkForgotPassword("203.0.113.9", "fresh@example.test"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void resetPasswordNeverUsesRawTokenAsLimiterKey() {
        RateLimiter limiter = mock(RateLimiter.class);
        when(limiter.tryAcquire(anyString(), anyInt(), any(Duration.class)))
                .thenReturn(RateLimiter.Decision.allow());
        AuthRateLimitService service = new AuthRateLimitService(limiter);

        service.checkResetPassword("192.0.2.10", "super-secret-reset-token");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(limiter, org.mockito.Mockito.times(2))
                .tryAcquire(keyCaptor.capture(), anyInt(), any(Duration.class));
        List<String> keys = keyCaptor.getAllValues();
        assertThat(keys).hasSize(2);
        assertThat(keys).allSatisfy(key -> assertThat(key).doesNotContain("super-secret-reset-token"));
        assertThat(keys).anyMatch(key -> key.startsWith("reset-password|identifier|"));
        assertThat(keys).anyMatch(key -> key.equals("reset-password|ip|192.0.2.10"));
    }

    @Test
    void deniedIdentifierDecisionDeterminesRetryAfter() {
        RateLimiter limiter = mock(RateLimiter.class);
        when(limiter.tryAcquire(anyString(), anyInt(), any(Duration.class)))
                .thenReturn(RateLimiter.Decision.allow(), RateLimiter.Decision.deny(75));
        AuthRateLimitService service = new AuthRateLimitService(limiter);

        assertThatThrownBy(() -> service.checkForgotPassword("192.0.2.10", "user@example.test"))
                .isInstanceOf(RateLimitExceededException.class)
                .satisfies(ex -> assertThat(((RateLimitExceededException) ex).getRetryAfterSeconds())
                        .isEqualTo(75));
    }
}
