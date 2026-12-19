package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;

/** POST /api/documents/{id}/versions/{versionId}/signature. */
public record SignVersionRequest(
        @NotBlank String signatureBase64,
        @NotBlank String algorithm
) {
}
