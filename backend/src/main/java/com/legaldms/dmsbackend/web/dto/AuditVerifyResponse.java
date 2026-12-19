package com.legaldms.dmsbackend.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Result of PostgreSQL verify_audit_chain(). */
public record AuditVerifyResponse(
        @JsonProperty("isValid") boolean isValid,
        Long firstBrokenId
) {
}
