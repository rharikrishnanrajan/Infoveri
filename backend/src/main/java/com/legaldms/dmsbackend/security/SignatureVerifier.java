package com.legaldms.dmsbackend.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;

/**
 * Verifies detached digital signatures over a document version's SHA-256
 * fingerprint (the lowercase hex string as UTF-8 bytes).
 */
public final class SignatureVerifier {

    private static final Map<String, String> ALGORITHM_ALIASES = Map.of(
            "RS256", "SHA256withRSA",
            "RS384", "SHA384withRSA",
            "RS512", "SHA512withRSA",
            "ES256", "SHA256withECDSA",
            "ES384", "SHA384withECDSA",
            "ES512", "SHA512withECDSA"
    );

    private static final Map<String, String> KEY_FAMILIES = Map.of(
            "SHA256WITHRSA", "RSA",
            "SHA384WITHRSA", "RSA",
            "SHA512WITHRSA", "RSA",
            "SHA256WITHECDSA", "EC",
            "SHA384WITHECDSA", "EC",
            "SHA512WITHECDSA", "EC"
    );

    private SignatureVerifier() {
    }

    /**
     * Returns true only when the signature is valid for the given PEM public key,
     * fingerprint and algorithm. Throws IllegalArgumentException for malformed or
     * unsupported input.
     */
    public static boolean verify(String publicKeyPem, String sha256Hex,
                                 String requestedAlgorithm, String signatureBase64) {
        String normalizedAlgorithm = normalizeAlgorithm(requestedAlgorithm);
        String keyFamily = KEY_FAMILIES.get(normalizedAlgorithm.toUpperCase(Locale.ROOT));
        if (keyFamily == null) {
            throw new IllegalArgumentException("Unsupported signature algorithm");
        }
        if (sha256Hex == null || sha256Hex.isBlank()) {
            throw new IllegalArgumentException("Document fingerprint is missing");
        }
        if (signatureBase64 == null || signatureBase64.isBlank()) {
            throw new IllegalArgumentException("Signature must not be blank");
        }
        byte[] signatureBytes;
        try {
            signatureBytes = Base64.getDecoder().decode(signatureBase64.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Signature is not valid base64");
        }

        PublicKey publicKey = parsePublicKey(publicKeyPem, keyFamily);
        String normalizedHex = sha256Hex.trim().toLowerCase(Locale.ROOT);
        byte[] hexPayload = normalizedHex.getBytes(StandardCharsets.UTF_8);
        byte[] rawFingerprint = decodeFingerprint(normalizedHex);

        // The canonical payload is the UTF-8 fingerprint string. Also accept the
        // fingerprint as raw digest bytes, and raw (P1363) ECDSA signatures as
        // produced by browser Web Crypto, so clients do not fail on representation.
        if (verifyBytes(normalizedAlgorithm, publicKey, hexPayload, signatureBytes)) {
            return true;
        }
        if (rawFingerprint != null && verifyBytes(normalizedAlgorithm, publicKey, rawFingerprint, signatureBytes)) {
            return true;
        }
        if ("EC".equals(keyFamily)) {
            String p1363 = p1363Algorithm(normalizedAlgorithm);
            if (verifyBytes(p1363, publicKey, hexPayload, signatureBytes)) {
                return true;
            }
            return rawFingerprint != null && verifyBytes(p1363, publicKey, rawFingerprint, signatureBytes);
        }
        return false;
    }

    private static boolean verifyBytes(String algorithm, PublicKey publicKey,
                                       byte[] payload, byte[] signatureBytes) {
        try {
            Signature verifier = Signature.getInstance(algorithm);
            verifier.initVerify(publicKey);
            verifier.update(payload);
            return verifier.verify(signatureBytes);
        } catch (GeneralSecurityException ex) {
            return false;
        }
    }

    private static byte[] decodeFingerprint(String hex) {
        if (hex.length() != 64) {
            return null;
        }
        try {
            return java.util.HexFormat.of().parseHex(hex);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static String p1363Algorithm(String normalizedAlgorithm) {
        return normalizedAlgorithm + "inP1363Format";
    }

    public static String normalizeAlgorithm(String algorithm) {
        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException("Signature algorithm must not be blank");
        }
        String trimmed = algorithm.trim();
        String alias = ALGORITHM_ALIASES.get(trimmed.toUpperCase(Locale.ROOT));
        String normalized = alias != null ? alias : trimmed;
        String upper = normalized.toUpperCase(Locale.ROOT);
        if (!KEY_FAMILIES.containsKey(upper)) {
            throw new IllegalArgumentException("Unsupported signature algorithm");
        }
        return switch (upper) {
            case "SHA256WITHRSA" -> "SHA256withRSA";
            case "SHA384WITHRSA" -> "SHA384withRSA";
            case "SHA512WITHRSA" -> "SHA512withRSA";
            case "SHA256WITHECDSA" -> "SHA256withECDSA";
            case "SHA384WITHECDSA" -> "SHA384withECDSA";
            case "SHA512WITHECDSA" -> "SHA512withECDSA";
            default -> throw new IllegalArgumentException("Unsupported signature algorithm");
        };
    }

    private static PublicKey parsePublicKey(String pem, String keyFamily) {
        if (pem == null || pem.isBlank()) {
            throw new IllegalArgumentException("No signing public key configured");
        }
        String base64 = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der;
        try {
            der = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Signing public key is not valid PEM");
        }
        try {
            KeyFactory factory = KeyFactory.getInstance(keyFamily);
            return factory.generatePublic(new X509EncodedKeySpec(der));
        } catch (GeneralSecurityException ex) {
            throw new IllegalArgumentException("Signing public key is invalid for the algorithm");
        }
    }
}
