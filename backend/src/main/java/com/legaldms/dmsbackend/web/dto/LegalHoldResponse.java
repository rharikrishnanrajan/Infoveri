package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.LegalHold;
import com.legaldms.dmsbackend.domain.User;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LegalHoldResponse(
        UUID id,
        UUID documentId,
        String documentTitle,
        UUID caseId,
        String caseNumber,
        String reason,
        UserRef placedBy,
        OffsetDateTime placedAt,
        UserRef releasedBy,
        OffsetDateTime releasedAt,
        boolean active
) {
    public static LegalHoldResponse from(LegalHold hold) {
        Document document = hold.getDocument();
        User placedBy = hold.getPlacedBy();
        User releasedBy = hold.getReleasedBy();
        return new LegalHoldResponse(
                hold.getId(),
                document != null ? document.getId() : null,
                document != null ? document.getTitle() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getId() : null,
                document != null && document.getCaseEntity() != null
                        ? document.getCaseEntity().getCaseNumber() : null,
                hold.getReason(),
                placedBy != null ? new UserRef(placedBy.getId(), placedBy.getFullName()) : null,
                hold.getPlacedAt(),
                releasedBy != null ? new UserRef(releasedBy.getId(), releasedBy.getFullName()) : null,
                hold.getReleasedAt(),
                hold.getReleasedAt() == null
        );
    }
}
