package com.legaldms.dmsbackend.service;

/**
 * Raised when an uploaded file's real content type is not in the allowed list.
 */
public class UnsupportedFileTypeException extends RuntimeException {

    public UnsupportedFileTypeException(String message) {
        super(message);
    }
}
