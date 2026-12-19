package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** One ranked full-text search hit with its highlighted ts_headline snippet. */
public record SearchResultResponse(
        UUID id,
        String title,
        DocumentType docType,
        ClassificationLevel classification,
        List<String> tags,
        UUID caseId,
        String caseNumber,
        String snippet,
        double rank,
        OffsetDateTime createdAt
) {
}
