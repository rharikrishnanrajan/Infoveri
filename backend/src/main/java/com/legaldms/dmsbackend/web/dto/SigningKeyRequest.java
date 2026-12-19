package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SigningKeyRequest(
        @NotBlank(message = "Public key PEM is required")
        @Size(max = 20000, message = "Public key PEM is too large")
        String publicKeyPem
) {
}
