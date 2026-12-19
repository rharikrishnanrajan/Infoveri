package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.AuditLogRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.CustodyEventResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Document chain-of-custody timeline built from the append-only audit log. */
@Service
public class CustodyService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public CustodyService(DocumentRepository documentRepository,
                          UserRepository userRepository,
                          AuditLogRepository auditLogRepository,
                          AccessPolicy accessPolicy,
                          AuditService auditService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<CustodyEventResponse> timeline(UUID documentId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        if (!accessPolicy.canAccessDocument(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "No access to document", ipAddress);
            throw new EntityNotFoundException("Document not found");
        }
        return auditLogRepository
                .findDocumentCustodyEntries(document.getId(), document.getId().toString())
                .stream()
                .map(CustodyEventResponse::from)
                .toList();
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }

    private UUID caseId(Document document) {
        return document.getCaseEntity() != null ? document.getCaseEntity().getId() : null;
    }
}
