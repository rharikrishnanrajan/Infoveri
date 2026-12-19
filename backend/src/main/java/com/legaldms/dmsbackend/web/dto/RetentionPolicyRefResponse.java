package com.legaldms.dmsbackend.web.dto;

import java.util.UUID;

/** Minimal retention policy reference embedded in document detail. */
public record RetentionPolicyRefResponse(UUID id, String name) {
}
