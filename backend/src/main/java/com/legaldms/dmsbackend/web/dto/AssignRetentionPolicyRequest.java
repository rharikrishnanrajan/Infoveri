package com.legaldms.dmsbackend.web.dto;

import java.util.UUID;

/** PUT /api/documents/{id}/retention-policy; null policyId clears the policy. */
public record AssignRetentionPolicyRequest(UUID policyId) {
}
