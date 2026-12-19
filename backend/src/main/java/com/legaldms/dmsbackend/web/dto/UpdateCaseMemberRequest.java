package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import jakarta.validation.constraints.NotNull;

public record UpdateCaseMemberRequest(
        @NotNull(message = "Access level is required")
        AccessLevel access
) {
}
