package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.DocumentVersion;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Version metadata; storage paths are intentionally never included. */
public record DocumentVersionResponse(
        UUID id,
        Integer versionNo,
        String fileName,
        String mimeType,
        Long sizeBytes,
        String sha256,
        boolean signed,
        String signature,
        UserRef signedBy,
        OffsetDateTime signedAt,
        UserRef uploadedBy,
        OffsetDateTime uploadedAt
) {
    public static DocumentVersionResponse from(DocumentVersion version) {
        return new DocumentVersionResponse(
                version.getId(),
                version.getVersionNo(),
                version.getFileName(),
                version.getMimeType(),
                version.getSizeBytes(),
                version.getSha256(),
                version.getSignature() != null && !version.getSignature().isBlank(),
                version.getSignature(),
                version.getSignedBy() != null
                        ? new UserRef(version.getSignedBy().getId(), version.getSignedBy().getFullName())
                        : null,
                version.getSignedAt(),
                version.getUploadedBy() != null
                        ? new UserRef(version.getUploadedBy().getId(), version.getUploadedBy().getFullName())
                        : null,
                version.getUploadedAt()
        );
    }
}
