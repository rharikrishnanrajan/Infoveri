package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Entry returned by GET /api/shares/with-me. */
public record SharedWithMeResponse(
        UUID shareId,
        UUID documentId,
        String documentTitle,
        DocumentType docType,
        ClassificationLevel classification,
        UUID caseId,
        String caseNumber,
        AccessLevel access,
        UserRef sharedBy,
        OffsetDateTime expiresAt,
        OffsetDateTime sharedAt
) {
    public static SharedWithMeResponse from(DocumentShare share) {
        Document document = share.getDocument();
        User sharedBy = share.getSharedBy();
        return new SharedWithMeResponse(
                share.getId(),
                document != null ? document.getId() : null,
                document != null ? document.getTitle() : null,
                document != null ? document.getDocType() : null,
                document != null ? document.getClassification() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getId() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getCaseNumber() : null,
                share.getAccess(),
                sharedBy != null ? new UserRef(sharedBy.getId(), sharedBy.getFullName()) : null,
                share.getExpiresAt(),
                share.getCreatedAt()
        );
    }
}
