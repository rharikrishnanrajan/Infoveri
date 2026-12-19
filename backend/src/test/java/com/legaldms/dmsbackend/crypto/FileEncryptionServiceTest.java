package com.legaldms.dmsbackend.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileEncryptionServiceTest {

    private static final int CHUNK_SIZE = 1024 * 1024;
    private static final int TAG_SIZE = 16;
    private static final String PATH = "case-id/doc-id/v1.ive";

    private final Map<String, byte[]> keys = Map.of(
            "k1", key(1),
            "k2", key(2),
            "k3", key(3)
    );

    @Test
    void roundTripsEmptyAndBoundarySizes() throws Exception {
        int[] sizes = {0, 1, CHUNK_SIZE, CHUNK_SIZE + 1, 10 * 1024 * 1024};
        for (int size : sizes) {
            byte[] plaintext = data(size, size + 17);
            MutableKeyProvider provider = new MutableKeyProvider("k1", keys);
            FileEncryptionService service = new FileEncryptionService(provider);

            ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
            FileEncryptionService.EncryptionResult encryption =
                    service.encrypt(new ByteArrayInputStream(plaintext), PATH, encrypted);
            byte[] encryptedBytes = encrypted.toByteArray();

            assertThat(encryptedBytes).startsWith("IVE1".getBytes(StandardCharsets.US_ASCII));
            assertThat(encryption.sha256()).isEqualTo(sha256Hex(plaintext));
            assertThat(encryption.sizeBytes()).isEqualTo(size);
            assertThat(encryptedBytes.length).isGreaterThan(plaintext.length);

            ByteArrayOutputStream decrypted = new ByteArrayOutputStream();
            FileEncryptionService.DecryptionResult decryption =
                    service.decrypt(new ByteArrayInputStream(encryptedBytes), PATH, decrypted);
            assertThat(decrypted.toByteArray()).isEqualTo(plaintext);
            assertThat(decryption.sha256()).isEqualTo(sha256Hex(plaintext));
            assertThat(decryption.sizeBytes()).isEqualTo(size);
        }
    }

    @Test
    void emptyFileStillHasOneEmptyChunk() throws Exception {
        FileEncryptionService service = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream(new byte[0]), PATH, encrypted);
        byte[] bytes = encrypted.toByteArray();
        int headerEnd = 8 + ByteBuffer.wrap(bytes, 4, 4).getInt();
        assertThat(bytes.length - headerEnd).isEqualTo(TAG_SIZE);
    }

    @Test
    void tamperingWithAnyByteFailsDecryption() throws Exception {
        FileEncryptionService service = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        byte[] plaintext = "tamper check payload".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream(plaintext), PATH, encrypted);
        byte[] valid = encrypted.toByteArray();

        for (int i = 0; i < valid.length; i++) {
            byte[] tampered = valid.clone();
            tampered[i] ^= 0x01;
            int index = i;
            assertThatThrownBy(() -> service.decrypt(new ByteArrayInputStream(tampered), PATH,
                    new ByteArrayOutputStream()))
                    .as("tampered byte %d", index)
                    .isInstanceOf(FileEncryptionException.class);
        }
    }

    @Test
    void truncationFailsDecryption() throws Exception {
        FileEncryptionService service = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        byte[] plaintext = data(CHUNK_SIZE + 100, 7);
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream(plaintext), PATH, encrypted);
        byte[] valid = encrypted.toByteArray();

        int[] lengths = {0, 3, 4, 7, 8, 12, valid.length / 2, valid.length - 1,
                rfindHeaderEnd(valid) + CHUNK_SIZE + TAG_SIZE};
        for (int length : lengths) {
            if (length < 0 || length >= valid.length) {
                continue;
            }
            byte[] truncated = Arrays.copyOf(valid, length);
            assertThatThrownBy(() -> service.decrypt(new ByteArrayInputStream(truncated), PATH,
                    new ByteArrayOutputStream()))
                    .as("truncated to %d bytes", length)
                    .isInstanceOf(FileEncryptionException.class);
        }
    }

    @Test
    void reorderedChunksFailDecryption() throws Exception {
        FileEncryptionService service = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        byte[] plaintext = data(2 * CHUNK_SIZE + 10, 11);
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream(plaintext), PATH, encrypted);
        byte[] valid = encrypted.toByteArray();

        int headerEnd = 8 + ByteBuffer.wrap(valid, 4, 4).getInt();
        int fullChunk = CHUNK_SIZE + TAG_SIZE;
        byte[] reordered = valid.clone();
        System.arraycopy(valid, headerEnd, reordered, headerEnd + fullChunk, fullChunk);
        System.arraycopy(valid, headerEnd + fullChunk, reordered, headerEnd, fullChunk);

        assertThatThrownBy(() -> service.decrypt(new ByteArrayInputStream(reordered), PATH,
                new ByteArrayOutputStream()))
                .isInstanceOf(FileEncryptionException.class);
    }

    @Test
    void swappedStoragePathFailsDecryption() throws Exception {
        FileEncryptionService service = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream("path bound".getBytes(StandardCharsets.UTF_8)), PATH, encrypted);

        assertThatThrownBy(() -> service.decrypt(new ByteArrayInputStream(encrypted.toByteArray()),
                "other-case/doc-id/v1.ive", new ByteArrayOutputStream()))
                .isInstanceOf(FileEncryptionException.class);
    }

    @Test
    void wrongKeyForSameKeyIdFailsDecryption() throws Exception {
        FileEncryptionService encrypting = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        encrypting.encrypt(new ByteArrayInputStream("secret".getBytes(StandardCharsets.UTF_8)), PATH, encrypted);

        FileEncryptionService wrongKeyService = new FileEncryptionService(
                new MutableKeyProvider("k1", Map.of("k1", key(99))));
        assertThatThrownBy(() -> wrongKeyService.decrypt(new ByteArrayInputStream(encrypted.toByteArray()),
                PATH, new ByteArrayOutputStream()))
                .isInstanceOf(FileEncryptionException.class);
    }

    @Test
    void unknownKeyIdFailsClearly() throws Exception {
        FileEncryptionService encrypting = new FileEncryptionService(new MutableKeyProvider("k1", keys));
        ByteArrayOutputStream encrypted = new ByteArrayOutputStream();
        encrypting.encrypt(new ByteArrayInputStream("secret".getBytes(StandardCharsets.UTF_8)), PATH, encrypted);

        FileEncryptionService missingKeyService = new FileEncryptionService(
                new MutableKeyProvider("k1", Map.of()));
        assertThatThrownBy(() -> missingKeyService.decrypt(new ByteArrayInputStream(encrypted.toByteArray()),
                PATH, new ByteArrayOutputStream()))
                .isInstanceOf(UnknownEncryptionKeyException.class)
                .hasMessageContaining("k1");
    }

    @Test
    void keyRotationKeepsOldFilesReadableAndUsesNewActiveKey() throws Exception {
        MutableKeyProvider provider = new MutableKeyProvider("k1", keys);
        FileEncryptionService service = new FileEncryptionService(provider);

        ByteArrayOutputStream oldEncrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream("old file".getBytes(StandardCharsets.UTF_8)), PATH, oldEncrypted);
        assertThat(headerText(oldEncrypted.toByteArray())).contains("\"kid\":\"k1\"");

        provider.setActiveKeyId("k2");
        ByteArrayOutputStream oldDecrypted = new ByteArrayOutputStream();
        service.decrypt(new ByteArrayInputStream(oldEncrypted.toByteArray()), PATH, oldDecrypted);
        assertThat(oldDecrypted.toString(StandardCharsets.UTF_8)).isEqualTo("old file");

        ByteArrayOutputStream newEncrypted = new ByteArrayOutputStream();
        service.encrypt(new ByteArrayInputStream("new file".getBytes(StandardCharsets.UTF_8)), PATH, newEncrypted);
        assertThat(headerText(newEncrypted.toByteArray())).contains("\"kid\":\"k2\"");

        ByteArrayOutputStream newDecrypted = new ByteArrayOutputStream();
        service.decrypt(new ByteArrayInputStream(newEncrypted.toByteArray()), PATH, newDecrypted);
        assertThat(newDecrypted.toString(StandardCharsets.UTF_8)).isEqualTo("new file");

        FileEncryptionService onlyOldKey = new FileEncryptionService(
                new MutableKeyProvider("k1", Map.of("k1", keys.get("k1"))));
        assertThatThrownBy(() -> onlyOldKey.decrypt(new ByteArrayInputStream(newEncrypted.toByteArray()),
                PATH, new ByteArrayOutputStream()))
                .isInstanceOf(UnknownEncryptionKeyException.class);
    }

    @Test
    void envKeyProviderLoadsConfiguredKeysWithoutLogging() {
        byte[] keyBytes = key(5);
        var environment = new org.springframework.mock.env.MockEnvironment()
                .withProperty("app.encryption.active-key-id", "k1")
                .withProperty("FILE_ENCRYPTION_KEY_K1", Base64.getEncoder().encodeToString(keyBytes));
        EnvKeyProvider provider = new EnvKeyProvider(environment);

        assertThat(provider.getActiveKeyId()).isEqualTo("k1");
        SecretKey key = provider.getKey("k1");
        assertThat(key.getEncoded()).containsExactly(keyBytes);
        assertThatThrownBy(() -> provider.getKey("missing"))
                .isInstanceOf(UnknownEncryptionKeyException.class);
    }

    private static int rfindHeaderEnd(byte[] encrypted) {
        return 8 + ByteBuffer.wrap(encrypted, 4, 4).getInt();
    }

    private static String headerText(byte[] encrypted) {
        int length = ByteBuffer.wrap(encrypted, 4, 4).getInt();
        return new String(encrypted, 8, length, StandardCharsets.UTF_8);
    }

    private static byte[] key(int seed) {
        byte[] key = new byte[32];
        new Random(seed).nextBytes(key);
        return key;
    }

    private static byte[] data(int size, int seed) {
        byte[] data = new byte[size];
        new Random(seed).nextBytes(data);
        return data;
    }

    private static String sha256Hex(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static final class MutableKeyProvider implements KeyProvider {
        private final Map<String, SecretKey> keys = new ConcurrentHashMap<>();
        private volatile String activeKeyId;

        private MutableKeyProvider(String activeKeyId, Map<String, byte[]> keyBytes) {
            this.activeKeyId = activeKeyId;
            keyBytes.forEach((id, bytes) -> keys.put(id, new SecretKeySpec(bytes, "AES")));
        }

        private void setActiveKeyId(String activeKeyId) {
            this.activeKeyId = activeKeyId;
        }

        @Override
        public String getActiveKeyId() {
            return activeKeyId;
        }

        @Override
        public SecretKey getKey(String keyId) {
            SecretKey key = keys.get(keyId);
            if (key == null) {
                throw new UnknownEncryptionKeyException("No encryption key configured for key id '" + keyId + "'");
            }
            return key;
        }
    }
}
