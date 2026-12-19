package com.legaldms.dmsbackend.crypto;

/**
 * Raised when an IVE1 header references a key id that is not configured.
 */
public class UnknownEncryptionKeyException extends FileEncryptionException {

    public UnknownEncryptionKeyException(String message) {
        super(message);
    }
}
