package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.DocumentType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** POST /api/retention-policies and PUT /api/retention-policies/{id}. */
public record RetentionPolicyRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,
        List<DocumentType> appliesTo,
        @Min(value = 1, message = "Retention years must be positive")
        Integer retentionYears,
        Boolean keepUntilCaseClosed
) {
}
