package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Case detail: includes the caller's access level, member count and document
 * count as required by the API contract.
 */
public record CaseDetailResponse(
        UUID id,
        String caseNumber,
        String title,
        String description,
        ClassificationLevel classification,
        CaseStatus status,
        UserRef leadOfficer,
        UserRef createdBy,
        AccessLevel accessLevel,
        long memberCount,
        long documentCount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime closedAt
) {
    public static CaseDetailResponse from(Case caseEntity, AccessLevel accessLevel,
                                          long memberCount, long documentCount) {
        return new CaseDetailResponse(
                caseEntity.getId(),
                caseEntity.getCaseNumber(),
                caseEntity.getTitle(),
                caseEntity.getDescription(),
                caseEntity.getClassification(),
                caseEntity.getStatus(),
                caseEntity.getLeadOfficer() != null
                        ? new UserRef(caseEntity.getLeadOfficer().getId(), caseEntity.getLeadOfficer().getFullName())
                        : null,
                caseEntity.getCreatedBy() != null
                        ? new UserRef(caseEntity.getCreatedBy().getId(), caseEntity.getCreatedBy().getFullName())
                        : null,
                accessLevel,
                memberCount,
                documentCount,
                caseEntity.getCreatedAt(),
                caseEntity.getUpdatedAt(),
                caseEntity.getClosedAt()
        );
    }
}
