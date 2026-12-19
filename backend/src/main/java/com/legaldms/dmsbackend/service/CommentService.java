package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentComment;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.DocumentCommentRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.CommentResponse;
import com.legaldms.dmsbackend.web.dto.CreateCommentRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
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
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CommentService {

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "id");

    private final DocumentCommentRepository documentCommentRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public CommentService(DocumentCommentRepository documentCommentRepository,
                          DocumentRepository documentRepository,
                          UserRepository userRepository,
                          AccessPolicy accessPolicy,
                          AuditService auditService) {
        this.documentCommentRepository = documentCommentRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CommentResponse> list(UUID documentId, Pageable pageable,
                                              UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        Pageable sanitized = PageableSupport.sanitize(
                pageable, SORT_FIELDS, Sort.by(Sort.Direction.ASC, "createdAt"));
        return PageResponse.from(documentCommentRepository.findByDocument(document, sanitized)
                .map(CommentResponse::from));
    }

    @Transactional
    public CommentResponse create(UUID documentId, CreateCommentRequest request,
                                  UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        if (!accessPolicy.canCommentOnDocument(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        String body = request.body() == null ? "" : request.body().trim();
        if (body.isEmpty()) {
            throw new IllegalArgumentException("Comment body must not be blank");
        }

        DocumentComment comment = new DocumentComment();
        comment.setDocument(document);
        comment.setUser(user);
        comment.setBody(body);
        comment.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        comment = documentCommentRepository.saveAndFlush(comment);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("commentId", comment.getId().toString());
        details.put("documentId", document.getId().toString());
        details.put("length", body.length());
        auditService.log(AuditService.Action.DOCUMENT_COMMENT_ADDED,
                user.getId(), user.getEmail(), document.getId(), caseId(document), details, ipAddress);
        return CommentResponse.from(comment);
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
