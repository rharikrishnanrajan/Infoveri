package com.legaldms.dmsbackend.storage;

import java.util.Objects;
import java.util.UUID;

/**
 * Generates opaque object names. The original file name, title and MIME type
 * are never part of the storage path.
 */
public final class StoragePaths {

    private StoragePaths() {
    }

    public static String objectName(UUID caseId, UUID documentId, int versionNo) {
        Objects.requireNonNull(caseId, "caseId");
        Objects.requireNonNull(documentId, "documentId");
        if (versionNo < 1) {
            throw new IllegalArgumentException("Version number must be positive");
        }
        return caseId + "/" + documentId + "/v" + versionNo + ".ive";
    }
}
