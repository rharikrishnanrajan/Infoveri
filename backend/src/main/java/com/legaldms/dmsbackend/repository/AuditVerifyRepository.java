package com.legaldms.dmsbackend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Calls the database-owned audit chain verification function. */
@Repository
public class AuditVerifyRepository {

    private static final String VERIFY_SQL =
            "SELECT is_valid, first_broken_id FROM public.verify_audit_chain()";

    private final JdbcTemplate jdbcTemplate;

    public AuditVerifyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ChainVerification verifyChain() {
        return jdbcTemplate.queryForObject(VERIFY_SQL, (rs, rowNum) -> {
            boolean valid = rs.getBoolean(1);
            Object brokenValue = rs.getObject(2);
            Long firstBrokenId = brokenValue == null ? null : ((Number) brokenValue).longValue();
            return new ChainVerification(valid, firstBrokenId);
        });
    }

    public record ChainVerification(boolean valid, Long firstBrokenId) {
    }
}
