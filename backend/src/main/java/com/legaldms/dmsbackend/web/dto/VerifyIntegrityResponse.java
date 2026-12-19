package com.legaldms.dmsbackend.web.dto;

import java.time.OffsetDateTime;

/** Integrity verification result for a document version. */
public record VerifyIntegrityResponse(
        boolean valid,
        boolean encryptionValid,
        String expectedSha256,
        String actualSha256,
        OffsetDateTime checkedAt
) {
}
