package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Approval;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ApprovalResponse(
        UUID id,
        UUID documentId,
        String documentTitle,
        UUID caseId,
        String caseNumber,
        UUID versionId,
        Integer versionNo,
        ApprovalStatus status,
        String comment,
        UserRef requestedBy,
        UserRef reviewer,
        OffsetDateTime requestedAt,
        OffsetDateTime decidedAt
) {
    public static ApprovalResponse from(Approval approval) {
        Document document = approval.getDocument();
        DocumentVersion version = approval.getVersion();
        User requestedBy = approval.getRequestedBy();
        User reviewer = approval.getReviewer();
        return new ApprovalResponse(
                approval.getId(),
                document != null ? document.getId() : null,
                document != null ? document.getTitle() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getId() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getCaseNumber() : null,
                version != null ? version.getId() : null,
                version != null ? version.getVersionNo() : null,
                approval.getStatus(),
                approval.getComment(),
                requestedBy != null ? new UserRef(requestedBy.getId(), requestedBy.getFullName()) : null,
                reviewer != null ? new UserRef(reviewer.getId(), reviewer.getFullName()) : null,
                approval.getRequestedAt(),
                approval.getDecidedAt()
        );
    }
}
