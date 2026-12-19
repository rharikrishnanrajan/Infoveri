package com.legaldms.dmsbackend.web.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Safe recent-activity projection for the dashboard (no IP or chain hashes). */
public record DashboardActivityResponse(
        Long id,
        OffsetDateTime occurredAt,
        UUID userId,
        String userEmail,
        String userFullName,
        String action,
        String entityType,
        UUID entityId,
        UUID caseId,
        UUID documentId,
        String documentTitle,
        Map<String, Object> details
) {
}
