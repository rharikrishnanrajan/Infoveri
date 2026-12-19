package com.legaldms.dmsbackend.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRateLimiterTest {

    @Test
    void allowsRequestsUpToLimitThenDeniesWithRetryAfterUntilWindowResets() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(clock);

        assertThat(limiter.tryAcquire("login|ip|1.2.3.4", 2, Duration.ofSeconds(10)).allowed()).isTrue();
        assertThat(limiter.tryAcquire("login|ip|1.2.3.4", 2, Duration.ofSeconds(10)).allowed()).isTrue();

        RateLimiter.Decision denied = limiter.tryAcquire("login|ip|1.2.3.4", 2, Duration.ofSeconds(10));
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.retryAfterSeconds()).isEqualTo(10);

        clock.advance(Duration.ofSeconds(4));
        RateLimiter.Decision stillDenied = limiter.tryAcquire("login|ip|1.2.3.4", 2, Duration.ofSeconds(10));
        assertThat(stillDenied.allowed()).isFalse();
        assertThat(stillDenied.retryAfterSeconds()).isEqualTo(6);

        clock.advance(Duration.ofSeconds(6));
        assertThat(limiter.tryAcquire("login|ip|1.2.3.4", 2, Duration.ofSeconds(10)).allowed()).isTrue();
    }

    @Test
    void tracksKeysIndependently() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(
                new MutableClock(Instant.parse("2026-01-01T00:00:00Z")));

        assertThat(limiter.tryAcquire("key-a", 1, Duration.ofMinutes(1)).allowed()).isTrue();
        assertThat(limiter.tryAcquire("key-a", 1, Duration.ofMinutes(1)).allowed()).isFalse();
        assertThat(limiter.tryAcquire("key-b", 1, Duration.ofMinutes(1)).allowed()).isTrue();
    }

    @Test
    void allowsWhenKeyOrLimitInvalid() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(
                new MutableClock(Instant.parse("2026-01-01T00:00:00Z")));

        assertThat(limiter.tryAcquire(null, 1, Duration.ofMinutes(1)).allowed()).isTrue();
        assertThat(limiter.tryAcquire("key", 0, Duration.ofMinutes(1)).allowed()).isTrue();
        assertThat(limiter.tryAcquire("key", 1, Duration.ZERO).allowed()).isTrue();
    }

    private static final class MutableClock extends Clock {

        private Instant instant;
        private final ZoneId zone = ZoneOffset.UTC;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
