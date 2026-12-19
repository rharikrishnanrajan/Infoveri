package com.legaldms.dmsbackend.web.dto;

/** Caller permissions for a document, computed through AccessPolicy. */
public record DocumentPermissionsResponse(
        boolean canView,
        boolean canDownload,
        boolean canComment,
        boolean canUploadVersion,
        boolean canEditMetadata,
        boolean canSign,
        boolean canManageShares,
        boolean canRequestApproval
) {
    public static DocumentPermissionsResponse none() {
        return new DocumentPermissionsResponse(false, false, false, false, false, false, false, false);
    }
}
