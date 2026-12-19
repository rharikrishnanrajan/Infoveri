package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Partial update: null properties are left unchanged. */
public record UpdateCaseRequest(
        @Size(min = 1, max = 500, message = "Title must be between 1 and 500 characters")
        String title,
        @Size(max = 10000, message = "Description must be at most 10000 characters")
        String description,
        ClassificationLevel classification,
        CaseStatus status,
        UUID leadOfficerId
) {
}
