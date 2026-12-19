package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.AuditLog;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Timeline event for a document's chain of custody. */
public record CustodyEventResponse(
        Long id,
        OffsetDateTime occurredAt,
        UUID userId,
        String userEmail,
        String action,
        String entityType,
        UUID entityId,
        UUID caseId,
        Map<String, Object> details,
        String prevHash,
        String rowHash
) {
    public static CustodyEventResponse from(AuditLog log) {
        return new CustodyEventResponse(
                log.getId(),
                log.getOccurredAt(),
                log.getUserId(),
                log.getUserEmail(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getCaseId(),
                log.getDetails() != null ? log.getDetails() : Map.of(),
                log.getPrevHash(),
                log.getRowHash()
        );
    }
}
