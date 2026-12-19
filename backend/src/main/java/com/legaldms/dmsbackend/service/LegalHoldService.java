package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.LegalHold;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.LegalHoldRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.LegalHoldRequest;
import com.legaldms.dmsbackend.web.dto.LegalHoldResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LegalHoldService {

    private final LegalHoldRepository legalHoldRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public LegalHoldService(LegalHoldRepository legalHoldRepository,
                            DocumentRepository documentRepository,
                            UserRepository userRepository,
                            AccessPolicy accessPolicy,
                            AuditService auditService) {
        this.legalHoldRepository = legalHoldRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional
    public LegalHoldResponse place(UUID documentId, LegalHoldRequest request,
                                   UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        if (!accessPolicy.canManageLegalHold(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        String reason = request == null || request.reason() == null ? "" : request.reason().trim();
        if (reason.isEmpty()) {
            throw new IllegalArgumentException("Reason must not be blank");
        }
        if (legalHoldRepository.existsByDocumentAndReleasedAtIsNull(document)) {
            throw new ConflictException("Document already has an active legal hold");
        }

        LegalHold hold = new LegalHold();
        hold.setDocument(document);
        hold.setReason(reason);
        hold.setPlacedBy(user);
        hold.setPlacedAt(OffsetDateTime.now(ZoneOffset.UTC));
        hold = legalHoldRepository.saveAndFlush(hold);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("legalHoldId", hold.getId().toString());
        details.put("documentId", document.getId().toString());
        details.put("reason", reason);
        auditService.log(AuditService.Action.LEGAL_HOLD_PLACED,
                user.getId(), user.getEmail(), hold.getId(), caseId(document), details, ipAddress);
        return LegalHoldResponse.from(hold);
    }

    @Transactional
    public void release(UUID documentId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        if (!accessPolicy.canManageLegalHold(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        LegalHold hold = legalHoldRepository.findByDocumentAndReleasedAtIsNull(document)
                .orElseThrow(() -> new EntityNotFoundException("No active legal hold"));
        hold.setReleasedBy(user);
        hold.setReleasedAt(OffsetDateTime.now(ZoneOffset.UTC));
        legalHoldRepository.saveAndFlush(hold);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("legalHoldId", hold.getId().toString());
        details.put("documentId", document.getId().toString());
        auditService.log(AuditService.Action.LEGAL_HOLD_RELEASED,
                user.getId(), user.getEmail(), hold.getId(), caseId(document), details, ipAddress);
    }

    @Transactional(readOnly = true)
    public List<LegalHoldResponse> listActive(UserPrincipal principal) {
        User user = requireCurrentUser(principal);
        return legalHoldRepository.findByReleasedAtIsNullOrderByPlacedAtDesc().stream()
                .filter(hold -> hold.getDocument() != null
                        && accessPolicy.canAccessDocument(user, hold.getDocument()))
                .map(LegalHoldResponse::from)
                .toList();
    }

    private Document findDocument(UUID documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
    }

    private Document requireDocumentAccess(User user, Document document, String ipAddress) {
        if (!accessPolicy.canAccessDocument(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "No access to document", ipAddress);
            throw new EntityNotFoundException("Document not found");
        }
        return document;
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
