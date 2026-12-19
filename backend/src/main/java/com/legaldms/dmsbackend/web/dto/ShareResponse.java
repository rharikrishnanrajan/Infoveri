package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;

import java.time.OffsetDateTime;
import java.util.UUID;

/** A document share returned to users who can manage shares. */
public record ShareResponse(
        UUID id,
        UUID documentId,
        UserRef sharedWith,
        UserRef sharedBy,
        AccessLevel access,
        OffsetDateTime expiresAt,
        OffsetDateTime revokedAt,
        OffsetDateTime createdAt
) {
    public static ShareResponse from(DocumentShare share) {
        User sharedWith = share.getSharedWith();
        User sharedBy = share.getSharedBy();
        return new ShareResponse(
                share.getId(),
                share.getDocument() != null ? share.getDocument().getId() : null,
                sharedWith != null ? new UserRef(sharedWith.getId(), sharedWith.getFullName()) : null,
                sharedBy != null ? new UserRef(sharedBy.getId(), sharedBy.getFullName()) : null,
                share.getAccess(),
                share.getExpiresAt(),
                share.getRevokedAt(),
                share.getCreatedAt()
        );
    }
}
