package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCaseRequest(
        @NotBlank(message = "Case number is required")
        @Size(max = 100, message = "Case number must be at most 100 characters")
        String caseNumber,
        @NotBlank(message = "Title is required")
        @Size(max = 500, message = "Title must be at most 500 characters")
        String title,
        @Size(max = 10000, message = "Description must be at most 10000 characters")
        String description,
        @NotNull(message = "Classification is required")
        ClassificationLevel classification,
        @NotNull(message = "Lead officer is required")
        UUID leadOfficerId
) {
}
