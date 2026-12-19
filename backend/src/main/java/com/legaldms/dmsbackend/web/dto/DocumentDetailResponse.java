package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Document metadata, current version, approval status, active legal hold and caller permissions. */
public record DocumentDetailResponse(
        UUID id,
        UUID caseId,
        String caseNumber,
        DocumentType docType,
        String title,
        ClassificationLevel classification,
        List<String> tags,
        ApprovalStatus approvalStatus,
        DocumentVersionResponse currentVersion,
        RetentionPolicyRefResponse retentionPolicy,
        LegalHoldSummaryResponse activeLegalHold,
        UserRef createdBy,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        DocumentPermissionsResponse permissions
) {
    public static DocumentDetailResponse from(Document document,
                                              LegalHoldSummaryResponse activeLegalHold,
                                              DocumentPermissionsResponse permissions) {
        return new DocumentDetailResponse(
                document.getId(),
                document.getCaseEntity() != null ? document.getCaseEntity().getId() : null,
                document.getCaseEntity() != null ? document.getCaseEntity().getCaseNumber() : null,
                document.getDocType(),
                document.getTitle(),
                document.getClassification(),
                document.getTags() != null ? List.copyOf(document.getTags()) : List.of(),
                document.getApprovalStatus(),
                document.getCurrentVersion() != null
                        ? DocumentVersionResponse.from(document.getCurrentVersion())
                        : null,
                document.getRetentionPolicy() != null
                        ? new RetentionPolicyRefResponse(
                                document.getRetentionPolicy().getId(),
                                document.getRetentionPolicy().getName())
                        : null,
                activeLegalHold,
                document.getCreatedBy() != null
                        ? new UserRef(document.getCreatedBy().getId(), document.getCreatedBy().getFullName())
                        : null,
                document.getCreatedAt(),
                document.getUpdatedAt(),
                permissions
        );
    }
}
