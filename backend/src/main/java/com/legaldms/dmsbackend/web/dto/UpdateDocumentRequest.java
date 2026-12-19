package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** PATCH /api/documents/{id}; null fields are left unchanged. */
public record UpdateDocumentRequest(
        @Size(max = 500) String title,
        DocumentType docType,
        ClassificationLevel classification,
        @Size(max = 100) List<@NotBlank @Size(max = 100) String> tags
) {
}
