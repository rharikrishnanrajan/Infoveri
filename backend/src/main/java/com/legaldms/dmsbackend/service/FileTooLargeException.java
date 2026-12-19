package com.legaldms.dmsbackend.service;

/**
 * Raised when an upload exceeds the 50 MB plaintext limit.
 */
public class FileTooLargeException extends RuntimeException {

    public FileTooLargeException(String message) {
        super(message);
    }
}
