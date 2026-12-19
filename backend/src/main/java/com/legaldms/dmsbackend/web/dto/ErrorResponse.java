package com.legaldms.dmsbackend.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors,
        String code,
        String requestId
) {
    public ErrorResponse(OffsetDateTime timestamp, int status, String error, String message, String path) {
        this(timestamp, status, error, message, path, null, null, null);
    }

    public ErrorResponse(OffsetDateTime timestamp,
                         int status,
                         String error,
                         String message,
                         String path,
                         List<FieldError> fieldErrors) {
        this(timestamp, status, error, message, path, fieldErrors, null, null);
    }

    public ErrorResponse(OffsetDateTime timestamp,
                         int status,
                         String error,
                         String message,
                         String path,
                         String code) {
        this(timestamp, status, error, message, path, null, code, null);
    }

    public ErrorResponse(OffsetDateTime timestamp,
                         int status,
                         String error,
                         String message,
                         String path,
                         List<FieldError> fieldErrors,
                         String code) {
        this(timestamp, status, error, message, path, fieldErrors, code, null);
    }

    public record FieldError(String field, String message) {}
}
