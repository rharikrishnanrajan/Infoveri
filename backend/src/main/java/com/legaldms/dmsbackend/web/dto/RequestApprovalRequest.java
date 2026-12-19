package com.legaldms.dmsbackend.web.dto;

import java.util.UUID;

/** POST /api/documents/{id}/approvals; reviewerId is optional. */
public record RequestApprovalRequest(UUID reviewerId) {
}
