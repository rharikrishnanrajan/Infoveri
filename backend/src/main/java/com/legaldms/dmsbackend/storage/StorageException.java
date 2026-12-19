package com.legaldms.dmsbackend.storage;

/**
 * Upstream storage failure without exposing storage paths, keys or bodies.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
