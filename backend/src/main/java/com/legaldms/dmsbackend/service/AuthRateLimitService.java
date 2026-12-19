package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.security.RateLimiter;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Enforces per-IP and per-identifier limits on the public authentication
 * endpoints. Identifiers are normalized; reset tokens are hashed so raw tokens
 * never become limiter keys.
 */
@Service
public class AuthRateLimitService {

    static final Duration LOGIN_WINDOW = Duration.ofMinutes(1);
    static final int LOGIN_IP_LIMIT = 20;
    static final int LOGIN_IDENTIFIER_LIMIT = 10;

    static final Duration RECOVERY_WINDOW = Duration.ofMinutes(15);
    static final int FORGOT_PASSWORD_IP_LIMIT = 10;
    static final int FORGOT_PASSWORD_IDENTIFIER_LIMIT = 5;
    static final int RESET_PASSWORD_IP_LIMIT = 20;
    static final int RESET_PASSWORD_IDENTIFIER_LIMIT = 10;

    private final RateLimiter rateLimiter;

    public AuthRateLimitService(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    public void checkLogin(String ipAddress, String identifier) {
        enforce("login", ipAddress, normalize(identifier),
                LOGIN_IP_LIMIT, LOGIN_IDENTIFIER_LIMIT, LOGIN_WINDOW);
    }

    public void checkForgotPassword(String ipAddress, String email) {
        enforce("forgot-password", ipAddress, normalize(email),
                FORGOT_PASSWORD_IP_LIMIT, FORGOT_PASSWORD_IDENTIFIER_LIMIT, RECOVERY_WINDOW);
    }

    public void checkResetPassword(String ipAddress, String token) {
        String tokenKey = token == null || token.isBlank() ? null : sha256(token.trim());
        enforce("reset-password", ipAddress, tokenKey,
                RESET_PASSWORD_IP_LIMIT, RESET_PASSWORD_IDENTIFIER_LIMIT, RECOVERY_WINDOW);
    }

    private void enforce(String action, String ipAddress, String identifier,
                         int ipLimit, int identifierLimit, Duration window) {
        String ip = ipAddress == null || ipAddress.isBlank() ? "unknown" : ipAddress.trim();
        RateLimiter.Decision ipDecision =
                rateLimiter.tryAcquire(action + "|ip|" + ip, ipLimit, window);
        RateLimiter.Decision identifierDecision = identifier == null
                ? RateLimiter.Decision.allow()
                : rateLimiter.tryAcquire(action + "|identifier|" + identifier, identifierLimit, window);

        if (!ipDecision.allowed() || !identifierDecision.allowed()) {
            long retryAfter = Math.max(ipDecision.retryAfterSeconds(), identifierDecision.retryAfterSeconds());
            throw new RateLimitExceededException(retryAfter);
        }
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
