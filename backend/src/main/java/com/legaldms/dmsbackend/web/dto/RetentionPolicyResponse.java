package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.RetentionPolicy;
import com.legaldms.dmsbackend.domain.enums.DocumentType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record RetentionPolicyResponse(
        UUID id,
        String name,
        List<DocumentType> appliesTo,
        Integer retentionYears,
        boolean keepUntilCaseClosed,
        OffsetDateTime createdAt
) {
    public static RetentionPolicyResponse from(RetentionPolicy policy) {
        return new RetentionPolicyResponse(
                policy.getId(),
                policy.getName(),
                policy.getAppliesTo() != null ? List.copyOf(policy.getAppliesTo()) : List.of(),
                policy.getRetentionYears(),
                Boolean.TRUE.equals(policy.getKeepUntilCaseClosed()),
                policy.getCreatedAt()
        );
    }
}
