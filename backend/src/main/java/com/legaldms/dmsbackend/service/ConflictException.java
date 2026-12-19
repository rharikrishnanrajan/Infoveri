package com.legaldms.dmsbackend.service;

/**
 * Thrown when a request conflicts with existing data, for example a duplicate
 * case number, email address or badge ID. Mapped to HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
