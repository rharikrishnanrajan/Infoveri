package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;

public record LegalAcceptRequest(
        @NotBlank(message = "Terms version is required")
        String termsVersion,
        @NotBlank(message = "Privacy version is required")
        String privacyVersion
) {}
