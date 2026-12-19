package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.AuditLog;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Read-only view of an append-only audit_log row. */
public record AuditLogResponse(
        Long id,
        OffsetDateTime occurredAt,
        UUID userId,
        String userEmail,
        String action,
        String entityType,
        UUID entityId,
        UUID caseId,
        UUID documentId,
        String documentTitle,
        Map<String, Object> details,
        String ipAddress,
        String prevHash,
        String rowHash
) {
    public static AuditLogResponse from(AuditLog log) {
        return from(log, resolveDocumentId(log), null);
    }

    public static AuditLogResponse from(AuditLog log, UUID documentId, String documentTitle) {
        return new AuditLogResponse(
                log.getId(),
                log.getOccurredAt(),
                log.getUserId(),
                log.getUserEmail(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getCaseId(),
                documentId,
                documentTitle,
                log.getDetails() != null ? log.getDetails() : Map.of(),
                log.getIpAddress(),
                log.getPrevHash(),
                log.getRowHash()
        );
    }

    /**
     * DOCUMENT rows carry the document id in entity_id; approval, legal-hold
     * and similar rows carry it as a safe string in details.documentId.
     */
    public static UUID resolveDocumentId(AuditLog log) {
        if (log == null) {
            return null;
        }
        if ("DOCUMENT".equals(log.getEntityType())) {
            return log.getEntityId();
        }
        Map<String, Object> details = log.getDetails();
        if (details == null) {
            return null;
        }
        Object value = details.get("documentId");
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value.toString());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
