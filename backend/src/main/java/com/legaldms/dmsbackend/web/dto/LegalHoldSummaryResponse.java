package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.LegalHold;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Summary of an active legal hold embedded in document detail. */
public record LegalHoldSummaryResponse(
        UUID id,
        String reason,
        UserRef placedBy,
        OffsetDateTime placedAt
) {
    public static LegalHoldSummaryResponse from(LegalHold hold) {
        return new LegalHoldSummaryResponse(
                hold.getId(),
                hold.getReason(),
                hold.getPlacedBy() != null
                        ? new UserRef(hold.getPlacedBy().getId(), hold.getPlacedBy().getFullName())
                        : null,
                hold.getPlacedAt()
        );
    }
}
