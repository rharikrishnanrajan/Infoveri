package com.legaldms.dmsbackend.crypto;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Loads AES-256 KEKs from environment/property configuration:
 * {@code FILE_ENCRYPTION_KEY_<ID>} or {@code app.encryption.keys.<id>}.
 * Key values are never logged.
 */
@Component
public class EnvKeyProvider implements KeyProvider {

    private static final String ENV_PREFIX = "FILE_ENCRYPTION_KEY_";
    private static final int KEY_BYTES = 32;

    private final Environment environment;
    private final ConcurrentMap<String, SecretKey> cache = new ConcurrentHashMap<>();

    public EnvKeyProvider(Environment environment) {
        this.environment = environment;
    }

    @Override
    public String getActiveKeyId() {
        String active = environment.getProperty("app.encryption.active-key-id");
        if (active == null || active.isBlank()) {
            throw new IllegalStateException("Active encryption key id is not configured");
        }
        return active.trim();
    }

    @Override
    public SecretKey getKey(String keyId) {
        if (keyId == null || keyId.isBlank()) {
            throw new UnknownEncryptionKeyException("Encryption key id is missing");
        }
        String id = keyId.trim();
        SecretKey cached = cache.get(id);
        if (cached != null) {
            return cached;
        }

        String encoded = resolveValue(id);
        if (encoded == null || encoded.isBlank()) {
            throw new UnknownEncryptionKeyException("No encryption key configured for key id '" + id + "'");
        }

        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(encoded.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Encryption key for key id '" + id + "' is not valid base64");
        }
        try {
            if (decoded.length != KEY_BYTES) {
                throw new IllegalStateException(
                        "Encryption key for key id '" + id + "' must decode to exactly " + KEY_BYTES + " bytes");
            }
            SecretKey key = new SecretKeySpec(decoded, "AES");
            SecretKey existing = cache.putIfAbsent(id, key);
            return existing != null ? existing : key;
        } finally {
            Arrays.fill(decoded, (byte) 0);
        }
    }

    private String resolveValue(String id) {
        String envName = ENV_PREFIX + id.toUpperCase(Locale.ROOT);
        String value = environment.getProperty(envName);
        if (value == null || value.isBlank()) {
            value = environment.getProperty(envName.toLowerCase(Locale.ROOT));
        }
        if (value == null || value.isBlank()) {
            value = environment.getProperty("app.encryption.keys." + id.toLowerCase(Locale.ROOT));
        }
        if (value == null || value.isBlank()) {
            value = environment.getProperty("app.encryption.keys." + id);
        }
        return value;
    }
}
