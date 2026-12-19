package com.legaldms.dmsbackend.security;

import java.time.Duration;

/**
 * Small rate limiting abstraction. The bundled implementation is in-memory;
 * swapping in a shared store (for example Redis) later only requires another
 * implementation of this interface.
 */
public interface RateLimiter {

    Decision tryAcquire(String key, int limit, Duration window);

    record Decision(boolean allowed, long retryAfterSeconds) {

        public static Decision allow() {
            return new Decision(true, 0L);
        }

        public static Decision deny(long retryAfterSeconds) {
            return new Decision(false, Math.max(1L, retryAfterSeconds));
        }
    }
}
