package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.UserRole;

import java.util.UUID;

/** Picker-friendly user reference: only id, fullName and role. */
public record UserLookupResponse(UUID id, String fullName, UserRole role) {
}
