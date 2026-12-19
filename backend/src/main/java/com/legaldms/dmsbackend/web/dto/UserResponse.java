package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * User representation for the ADMIN user-management endpoints. Never includes
 * the password hash or the full public key (only its fingerprint).
 */
public record UserResponse(
        UUID id,
        String fullName,
        String email,
        String badgeId,
        UserRole role,
        UUID departmentId,
        String department,
        UserStatus status,
        boolean twoFactorEnabled,
        String keyFingerprint,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt
) {
    public static UserResponse from(User user) {
        String department = user.getDepartment() != null ? user.getDepartment().getName() : null;
        UUID departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getBadgeId(),
                user.getRole(),
                departmentId,
                department,
                user.getStatus(),
                user.getTwoFactorEnabled() != null && user.getTwoFactorEnabled(),
                user.getKeyFingerprint(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
