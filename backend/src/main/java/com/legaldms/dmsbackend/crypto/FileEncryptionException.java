package com.legaldms.dmsbackend.crypto;

/**
 * Raised for malformed, truncated or unauthentic IVE1 data and crypto failures.
 * Messages are intentionally generic and never include key material.
 */
public class FileEncryptionException extends RuntimeException {

    public FileEncryptionException(String message) {
        super(message);
    }

    public FileEncryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
