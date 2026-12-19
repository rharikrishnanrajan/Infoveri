package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Document summary listed under a case; never includes storage paths. */
public record DocumentSummaryResponse(
        UUID id,
        DocumentType docType,
        String title,
        ClassificationLevel classification,
        List<String> tags,
        ApprovalStatus approvalStatus,
        UUID currentVersionId,
        Integer currentVersionNo,
        String sha256,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static DocumentSummaryResponse from(Document document) {
        return new DocumentSummaryResponse(
                document.getId(),
                document.getDocType(),
                document.getTitle(),
                document.getClassification(),
                document.getTags() != null ? List.copyOf(document.getTags()) : List.of(),
                document.getApprovalStatus(),
                document.getCurrentVersion() != null ? document.getCurrentVersion().getId() : null,
                document.getCurrentVersion() != null ? document.getCurrentVersion().getVersionNo() : null,
                document.getCurrentVersion() != null ? document.getCurrentVersion().getSha256() : null,
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }
}
