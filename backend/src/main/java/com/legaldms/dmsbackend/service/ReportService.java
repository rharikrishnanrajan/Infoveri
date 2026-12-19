package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.AuditCsvRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

/** Streamed audit CSV report for ADMIN/AUDITOR. */
@Service
public class ReportService {

    private final AuditCsvRepository auditCsvRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public ReportService(AuditCsvRepository auditCsvRepository,
                         UserRepository userRepository,
                         AccessPolicy accessPolicy,
                         AuditService auditService) {
        this.auditCsvRepository = auditCsvRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    public AuditCsvExport prepareAuditCsv(OffsetDateTime from, OffsetDateTime to,
                                          UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        if (!accessPolicy.canViewReports(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), null, null,
                    "REPORT", "Role cannot view reports", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
        return new AuditCsvExport(from, to);
    }

    public void streamAuditCsv(AuditCsvExport export, OutputStream outputStream) throws IOException {
        Writer writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
        auditCsvRepository.streamCsv(export.from(), export.to(), writer);
        writer.flush();
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }

    public record AuditCsvExport(OffsetDateTime from, OffsetDateTime to) {
    }
}
