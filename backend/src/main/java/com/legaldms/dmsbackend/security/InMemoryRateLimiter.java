package com.legaldms.dmsbackend.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fixed-window in-memory rate limiter. Each key gets its own window counter
 * and denied calls return the whole seconds until the window resets, suitable
 * for a Retry-After header.
 */
@Component
public class InMemoryRateLimiter implements RateLimiter {

    private static final long IDLE_EVICTION_MILLIS = Duration.ofHours(1).toMillis();
    private static final long CLEANUP_INTERVAL = 1024;

    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong operations = new AtomicLong();

    public InMemoryRateLimiter() {
        this(Clock.systemUTC());
    }

    InMemoryRateLimiter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Decision tryAcquire(String key, int limit, Duration window) {
        if (key == null || limit <= 0 || window == null || window.isZero() || window.isNegative()) {
            return Decision.allow();
        }

        long now = clock.millis();
        long windowMillis = window.toMillis();
        Window bucket = windows.computeIfAbsent(key, ignored -> new Window(now));

        Decision decision;
        synchronized (bucket) {
            if (now - bucket.windowStartMillis >= windowMillis) {
                bucket.windowStartMillis = now;
                bucket.count = 0;
            }
            if (bucket.count >= limit) {
                long remainingMillis = Math.max(1L, windowMillis - (now - bucket.windowStartMillis));
                long retryAfterSeconds = (remainingMillis + 999L) / 1000L;
                decision = Decision.deny(retryAfterSeconds);
            } else {
                bucket.count++;
                decision = Decision.allow();
            }
        }

        if ((operations.incrementAndGet() % CLEANUP_INTERVAL) == 0) {
            evictIdle(now);
        }
        return decision;
    }

    private void evictIdle(long now) {
        windows.entrySet().removeIf(entry -> {
            Window bucket = entry.getValue();
            synchronized (bucket) {
                return now - bucket.windowStartMillis > IDLE_EVICTION_MILLIS;
            }
        });
    }

    private static final class Window {
        private long windowStartMillis;
        private int count;

        private Window(long windowStartMillis) {
            this.windowStartMillis = windowStartMillis;
        }
    }
}
