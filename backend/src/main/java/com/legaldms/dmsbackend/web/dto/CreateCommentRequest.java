package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/documents/{id}/comments. */
public record CreateCommentRequest(
        @NotBlank(message = "Comment body is required")
        @Size(max = 10000, message = "Comment body must be at most 10000 characters")
        String body
) {
}
