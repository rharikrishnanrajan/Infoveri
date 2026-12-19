package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/documents/{id}/legal-hold. */
public record LegalHoldRequest(
        @NotBlank(message = "Reason is required")
        @Size(max = 10000, message = "Reason must be at most 10000 characters")
        String reason
) {
}
