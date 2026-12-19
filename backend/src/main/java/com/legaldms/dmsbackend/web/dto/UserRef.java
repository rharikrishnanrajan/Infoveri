package com.legaldms.dmsbackend.web.dto;

import java.util.UUID;

/** Minimal user reference returned inside case and member payloads. */
public record UserRef(UUID id, String fullName) {
}
