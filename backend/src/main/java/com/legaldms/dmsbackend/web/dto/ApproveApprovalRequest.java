package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.Size;

/** POST /api/approvals/{id}/approve; comment is optional. */
public record ApproveApprovalRequest(
        @Size(max = 10000, message = "Comment must be at most 10000 characters")
        String comment
) {
}
