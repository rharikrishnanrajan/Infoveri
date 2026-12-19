package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

/** POST /api/documents/{id}/shares. */
public record CreateShareRequest(
        @NotNull(message = "User is required")
        UUID userId,
        @NotNull(message = "Access level is required")
        AccessLevel access,
        OffsetDateTime expiresAt
) {
}
