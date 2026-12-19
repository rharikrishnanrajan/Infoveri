package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.AuditLog;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.AuditLogRepository;
import com.legaldms.dmsbackend.repository.AuditVerifyRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.AuditLogResponse;
import com.legaldms.dmsbackend.web.dto.AuditVerifyResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Read-only audit log listing and chain verification for ADMIN/AUDITOR. */
@Service
public class AuditQueryService {

    private static final Set<String> AUDIT_SORT_FIELDS = Set.of(
            "id", "occurredAt", "userId", "userEmail", "action", "entityType", "entityId", "caseId");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "occurredAt")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    private final AuditLogRepository auditLogRepository;
    private final AuditVerifyRepository auditVerifyRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public AuditQueryService(AuditLogRepository auditLogRepository,
                             AuditVerifyRepository auditVerifyRepository,
                             DocumentRepository documentRepository,
                             UserRepository userRepository,
                             AccessPolicy accessPolicy,
                             AuditService auditService) {
        this.auditLogRepository = auditLogRepository;
        this.auditVerifyRepository = auditVerifyRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(UUID userId,
                                               String action,
                                               UUID caseId,
                                               OffsetDateTime from,
                                               OffsetDateTime to,
                                               Pageable pageable,
                                               UserPrincipal principal,
                                               String ipAddress) {
        User user = requireCurrentUser(principal);
        requireAuditAccess(user, ipAddress);
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }

        Specification<AuditLog> spec = (root, query, cb) -> cb.conjunction();
        if (userId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("userId"), userId));
        }
        if (action != null && !action.isBlank()) {
            String normalizedAction = action.trim();
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), normalizedAction));
        }
        if (caseId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("caseId"), caseId));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("occurredAt"), to));
        }

        Pageable sanitized = PageableSupport.sanitize(pageable, AUDIT_SORT_FIELDS, DEFAULT_SORT);
        Page<AuditLog> page = auditLogRepository.findAll(spec, sanitized);

        Map<UUID, String> documentTitles = loadDocumentTitles(page.getContent());
        List<AuditLogResponse> content = page.getContent().stream()
                .map(log -> {
                    UUID documentId = AuditLogResponse.resolveDocumentId(log);
                    return AuditLogResponse.from(log, documentId,
                            documentId != null ? documentTitles.get(documentId) : null);
                })
                .toList();
        return PageResponse.of(content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AuditVerifyResponse verify(UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        requireAuditAccess(user, ipAddress);
        AuditVerifyRepository.ChainVerification verification = auditVerifyRepository.verifyChain();
        return new AuditVerifyResponse(verification.valid(), verification.firstBrokenId());
    }

    private void requireAuditAccess(User user, String ipAddress) {
        if (!accessPolicy.canViewAuditLog(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), null, null,
                    "AUDIT", "Role cannot view audit log", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
    }

    private Map<UUID, String> loadDocumentTitles(List<AuditLog> logs) {
        Set<UUID> documentIds = logs.stream()
                .map(AuditLogResponse::resolveDocumentId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (documentIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> titles = new HashMap<>();
        for (Document document : documentRepository.findAllById(documentIds)) {
            if (document.getId() != null) {
                titles.put(document.getId(), document.getTitle());
            }
        }
        return titles;
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }
}
