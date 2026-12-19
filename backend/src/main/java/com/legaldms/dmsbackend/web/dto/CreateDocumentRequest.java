package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Multipart {@code metadata} part for POST /api/documents. */
public record CreateDocumentRequest(
        @NotNull UUID caseId,
        @NotNull DocumentType docType,
        @NotBlank @Size(max = 500) String title,
        @NotNull ClassificationLevel classification,
        @Size(max = 100) List<@NotBlank @Size(max = 100) String> tags,
        UUID retentionPolicyId
) {
}
