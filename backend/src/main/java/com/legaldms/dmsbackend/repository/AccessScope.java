package com.legaldms.dmsbackend.repository;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Who a read query is running for. A null user id means the caller has global
 * document read access (ADMIN or AUDITOR); otherwise the repository applies
 * the SQL mirror of AccessPolicy#canAccessDocument.
 */
public record AccessScope(UUID userId, OffsetDateTime now) {

    public static AccessScope global() {
        return new AccessScope(null, null);
    }

    public static AccessScope forUser(UUID userId, OffsetDateTime now) {
        return new AccessScope(userId, now);
    }

    public boolean isGlobal() {
        return userId == null;
    }
}
