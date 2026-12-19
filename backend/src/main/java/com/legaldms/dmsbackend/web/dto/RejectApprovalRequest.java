package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/approvals/{id}/reject; a comment is required on rejection. */
public record RejectApprovalRequest(
        @NotBlank(message = "Comment is required when rejecting")
        @Size(max = 10000, message = "Comment must be at most 10000 characters")
        String comment
) {
}
