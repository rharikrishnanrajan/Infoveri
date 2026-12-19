package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.DocumentShareRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.CreateShareRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.ShareResponse;
import com.legaldms.dmsbackend.web.dto.SharedWithMeResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ShareService {

    private static final Set<String> SHARED_WITH_ME_SORT_FIELDS = Set.of("createdAt", "expiresAt", "access");

    private final DocumentRepository documentRepository;
    private final DocumentShareRepository documentShareRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ShareService(DocumentRepository documentRepository,
                        DocumentShareRepository documentShareRepository,
                        UserRepository userRepository,
                        AccessPolicy accessPolicy,
                        AuditService auditService,
                        NotificationService notificationService) {
        this.documentRepository = documentRepository;
        this.documentShareRepository = documentShareRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ShareResponse createShare(UUID documentId, CreateShareRequest request,
                                     UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        requireShareManagement(user, document, ipAddress);

        if (request.userId() == null) {
            throw new IllegalArgumentException("User is required");
        }
        AccessLevel access = request.access();
        if (access != AccessLevel.VIEW && access != AccessLevel.COMMENT) {
            throw new IllegalArgumentException("Share access must be VIEW or COMMENT");
        }
        if (request.userId().equals(user.getId())) {
            throw new IllegalArgumentException("Cannot share a document with yourself");
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (request.expiresAt() != null && !request.expiresAt().isAfter(now)) {
            throw new IllegalArgumentException("Share expiry must be in the future");
        }

        User target = userRepository.findById(request.userId())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (target.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("User is not active");
        }

        Optional<DocumentShare> existing = documentShareRepository.findByDocumentAndSharedWith(document, target);
        DocumentShare share;
        if (existing.isPresent()) {
            share = existing.get();
            share.setSharedBy(user);
            share.setAccess(access);
            share.setExpiresAt(request.expiresAt());
            share.setRevokedAt(null);
        } else {
            share = new DocumentShare();
            share.setDocument(document);
            share.setSharedWith(target);
            share.setSharedBy(user);
            share.setAccess(access);
            share.setExpiresAt(request.expiresAt());
            share.setCreatedAt(now);
        }
        share = documentShareRepository.saveAndFlush(share);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("shareId", share.getId().toString());
        details.put("documentId", document.getId().toString());
        details.put("sharedWithUserId", target.getId().toString());
        details.put("access", access.name());
        details.put("expiresAt", request.expiresAt() != null ? request.expiresAt().toString() : null);
        auditService.log(AuditService.Action.DOCUMENT_SHARED,
                user.getId(), user.getEmail(), document.getId(), caseId(document), details, ipAddress);

        notificationService.create(target, NotificationService.TYPE_DOCUMENT_SHARED,
                "Document \"" + document.getTitle() + "\" was shared with you", document);
        return ShareResponse.from(share);
    }

    @Transactional(readOnly = true)
    public List<ShareResponse> listShares(UUID documentId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        requireShareManagement(user, document, ipAddress);
        return documentShareRepository.findByDocumentAndRevokedAtIsNullOrderByCreatedAtDesc(document).stream()
                .map(ShareResponse::from)
                .toList();
    }

    @Transactional
    public void revokeShare(UUID documentId, UUID shareId,
                            UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        requireShareManagement(user, document, ipAddress);

        DocumentShare share = documentShareRepository.findById(shareId)
                .filter(s -> s.getDocument() != null && documentId.equals(s.getDocument().getId()))
                .orElseThrow(() -> new EntityNotFoundException("Share not found"));
        if (share.getRevokedAt() != null) {
            return;
        }
        share.setRevokedAt(OffsetDateTime.now(ZoneOffset.UTC));
        documentShareRepository.saveAndFlush(share);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("shareId", share.getId().toString());
        details.put("documentId", document.getId().toString());
        if (share.getSharedWith() != null) {
            details.put("sharedWithUserId", share.getSharedWith().getId().toString());
        }
        auditService.log(AuditService.Action.DOCUMENT_SHARE_REVOKED,
                user.getId(), user.getEmail(), document.getId(), caseId(document), details, ipAddress);
    }

    @Transactional(readOnly = true)
    public PageResponse<SharedWithMeResponse> listSharedWithMe(UserPrincipal principal, Pageable pageable) {
        User user = requireCurrentUser(principal);
        Pageable sanitized = PageableSupport.sanitize(
                pageable, SHARED_WITH_ME_SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        var page = documentShareRepository.findActiveSharesForUser(
                user, OffsetDateTime.now(ZoneOffset.UTC), sanitized);
        return PageResponse.from(page.map(SharedWithMeResponse::from));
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

    private void requireShareManagement(User user, Document document, String ipAddress) {
        if (!accessPolicy.canManageDocumentShares(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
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
