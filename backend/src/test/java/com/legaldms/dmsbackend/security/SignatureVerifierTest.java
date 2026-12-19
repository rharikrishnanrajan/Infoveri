package com.legaldms.dmsbackend.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SignatureVerifierTest {

    private static final String FINGERPRINT =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @Test
    void verifiesRsaSignatureOverFingerprint() throws Exception {
        KeyPair keys = rsaKeys();
        String signature = sign(keys, "SHA256withRSA", FINGERPRINT);

        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "SHA256withRSA", signature)).isTrue();
        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "RS256", signature)).isTrue();
    }

    @Test
    void rejectsSignatureForDifferentFingerprintOrKey() throws Exception {
        KeyPair keys = rsaKeys();
        String signature = sign(keys, "SHA256withRSA", FINGERPRINT);
        String otherFingerprint = "0".repeat(64);

        assertThat(SignatureVerifier.verify(pem(keys), otherFingerprint, "SHA256withRSA", signature)).isFalse();
        assertThat(SignatureVerifier.verify(pem(rsaKeys()), FINGERPRINT, "SHA256withRSA", signature)).isFalse();
        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "SHA256withRSA",
                Base64.getEncoder().encodeToString("not a real signature".getBytes(StandardCharsets.UTF_8)))).isFalse();
    }

    @Test
    void verifiesEcdsaSignature() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair keys = generator.generateKeyPair();
        String signature = sign(keys, "SHA256withECDSA", FINGERPRINT);

        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "ES256", signature)).isTrue();
    }

    @Test
    void verifiesWebCryptoStyleP1363EcdsaSignature() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair keys = generator.generateKeyPair();
        String signature = sign(keys, "SHA256withECDSAinP1363Format", FINGERPRINT);

        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "ES256", signature)).isTrue();
    }

    @Test
    void verifiesSignatureOverRawFingerprintBytes() throws Exception {
        KeyPair keys = rsaKeys();
        byte[] raw = java.util.HexFormat.of().parseHex(FINGERPRINT);
        String signature = signBytes(keys, "SHA256withRSA", raw);

        assertThat(SignatureVerifier.verify(pem(keys), FINGERPRINT, "RS256", signature)).isTrue();
    }

    @Test
    void rejectsUnsupportedAlgorithmAndMalformedInput() {
        assertThatThrownBy(() -> SignatureVerifier.normalizeAlgorithm("MD5withRSA"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SignatureVerifier.verify(pem(rsaKeys()), FINGERPRINT,
                "SHA256withRSA", "not-base64!"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SignatureVerifier.verify("", FINGERPRINT, "SHA256withRSA", "AAAA"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static KeyPair rsaKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static String sign(KeyPair keys, String algorithm, String fingerprint) throws Exception {
        return signBytes(keys, algorithm, fingerprint.getBytes(StandardCharsets.UTF_8));
    }

    private static String signBytes(KeyPair keys, String algorithm, byte[] payload) throws Exception {
        Signature signer = Signature.getInstance(algorithm);
        signer.initSign(keys.getPrivate());
        signer.update(payload);
        return Base64.getEncoder().encodeToString(signer.sign());
    }

    private static String pem(KeyPair keys) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(keys.getPublic().getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----";
    }
}
