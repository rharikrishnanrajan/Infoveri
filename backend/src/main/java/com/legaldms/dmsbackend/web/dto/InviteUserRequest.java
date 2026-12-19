package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record InviteUserRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,
        @NotBlank(message = "Full name is required")
        @Size(max = 255, message = "Full name must be at most 255 characters")
        String fullName,
        @NotNull(message = "Role is required")
        UserRole role,
        UUID departmentId,
        @Size(max = 100, message = "Badge ID must be at most 100 characters")
        String badgeId
) {
}
