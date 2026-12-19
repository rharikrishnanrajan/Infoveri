package com.legaldms.dmsbackend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditServiceTest {

    private JdbcTemplate jdbcTemplate;
    private AuditService auditService;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        auditService = new AuditService(jdbcTemplate);
    }

    @Test
    void loginAuditUsesNotNullEntityTypeJsonDetailsAndSanitizedIp() {
        UUID userId = UUID.randomUUID();

        auditService.log(AuditService.Action.LOGIN_SUCCESS, userId, "user@example.test",
                userId, null, Map.of("method", "password"), "127.0.0.1");

        verify(jdbcTemplate).update(
                anyString(),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class),
                eq(userId),
                eq("user@example.test"),
                eq("LOGIN_SUCCESS"),
                eq("USER"),
                eq(userId),
                isNull(),
                eq("{\"method\":\"password\"}"),
                eq("127.0.0.1")
        );
    }

    @Test
    void auditWithNullDetailsAndInvalidIpStillProducesValidValues() {
        auditService.log(AuditService.Action.LOGOUT, null, null, null, null, null, "not-an-ip");

        verify(jdbcTemplate).update(
                anyString(),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class),
                isNull(),
                isNull(),
                eq("LOGOUT"),
                eq("USER"),
                isNull(),
                isNull(),
                eq("{}"),
                isNull()
        );
    }
}
