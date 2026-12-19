package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CaseSummaryResponse(
        UUID id,
        String caseNumber,
        String title,
        String description,
        ClassificationLevel classification,
        CaseStatus status,
        UserRef leadOfficer,
        AccessLevel accessLevel,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime closedAt
) {
    public static CaseSummaryResponse from(Case caseEntity, AccessLevel accessLevel) {
        return new CaseSummaryResponse(
                caseEntity.getId(),
                caseEntity.getCaseNumber(),
                caseEntity.getTitle(),
                caseEntity.getDescription(),
                caseEntity.getClassification(),
                caseEntity.getStatus(),
                caseEntity.getLeadOfficer() != null
                        ? new UserRef(caseEntity.getLeadOfficer().getId(), caseEntity.getLeadOfficer().getFullName())
                        : null,
                accessLevel,
                caseEntity.getCreatedAt(),
                caseEntity.getUpdatedAt(),
                caseEntity.getClosedAt()
        );
    }
}
