package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Approval;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.ApprovalRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.ApprovalResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.RequestApprovalRequest;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ApprovalService {

    private static final Set<String> PENDING_SORT_FIELDS = Set.of("requestedAt");

    private final ApprovalRepository approvalRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ApprovalService(ApprovalRepository approvalRepository,
                           DocumentRepository documentRepository,
                           UserRepository userRepository,
                           AccessPolicy accessPolicy,
                           AuditService auditService,
                           NotificationService notificationService) {
        this.approvalRepository = approvalRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ApprovalResponse requestApproval(UUID documentId, RequestApprovalRequest request,
                                            UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Document document = requireDocumentAccess(user, findDocument(documentId), ipAddress);
        if (!accessPolicy.canRequestApproval(user, document.getCaseEntity())) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        DocumentVersion version = document.getCurrentVersion();
        if (version == null) {
            throw new ConflictException("Document has no current version");
        }
        if (approvalRepository.existsByDocumentAndVersionAndStatusIn(
                document, version, List.of(ApprovalStatus.PENDING, ApprovalStatus.APPROVED))) {
            throw new ConflictException("Approval already pending or approved for the current version");
        }

        User reviewer = null;
        UUID reviewerId = request != null ? request.reviewerId() : null;
        if (reviewerId != null) {
            reviewer = userRepository.findById(reviewerId)
                    .orElseThrow(() -> new EntityNotFoundException("Reviewer not found"));
            if (reviewer.getStatus() != UserStatus.ACTIVE) {
                throw new IllegalArgumentException("Reviewer is not active");
            }
            if (!accessPolicy.canApprove(reviewer)) {
                throw new IllegalArgumentException("Reviewer is not eligible to approve documents");
            }
            if (!accessPolicy.canAccessDocument(reviewer, document)) {
                throw new IllegalArgumentException("Reviewer does not have access to this document");
            }
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Approval approval = new Approval();
        approval.setDocument(document);
        approval.setVersion(version);
        approval.setRequestedBy(user);
        approval.setReviewer(reviewer);
        approval.setStatus(ApprovalStatus.PENDING);
        approval.setRequestedAt(now);
        approval = approvalRepository.saveAndFlush(approval);

        document.setApprovalStatus(ApprovalStatus.PENDING);
        documentRepository.saveAndFlush(document);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("approvalId", approval.getId().toString());
        details.put("documentId", document.getId().toString());
        details.put("versionId", version.getId().toString());
        details.put("versionNo", version.getVersionNo());
        details.put("reviewerId", reviewer != null ? reviewer.getId().toString() : null);
        auditService.log(AuditService.Action.APPROVAL_REQUESTED,
                user.getId(), user.getEmail(), approval.getId(), caseId(document), details, ipAddress);

        if (reviewer != null) {
            notificationService.create(reviewer, NotificationService.TYPE_APPROVAL_REQUESTED,
                    "Approval requested for document \"" + document.getTitle() + "\"", document);
        }
        return ApprovalResponse.from(approval);
    }

    @Transactional(readOnly = true)
    public PageResponse<ApprovalResponse> listPending(Pageable pageable,
                                                      UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        if (!accessPolicy.canApprove(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), null, null,
                    "APPROVAL", "Role cannot approve documents", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        Pageable sanitized = PageableSupport.sanitize(
                pageable, PENDING_SORT_FIELDS, Sort.by(Sort.Direction.ASC, "requestedAt"));

        List<Approval> visible = approvalRepository
                .findPendingForApprover(user, ApprovalStatus.PENDING).stream()
                .filter(a -> a.getDocument() != null && accessPolicy.canAccessDocument(user, a.getDocument()))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        Sort.Order order = sanitized.getSort().getOrderFor("requestedAt");
        boolean descending = order != null && order.isDescending();
        Comparator<Approval> comparator = Comparator.comparing(
                Approval::getRequestedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        if (descending) {
            comparator = comparator.reversed();
        }
        visible.sort(comparator);

        int pageNumber = sanitized.getPageNumber();
        int pageSize = sanitized.getPageSize();
        long total = visible.size();
        long fromLong = (long) pageNumber * pageSize;
        List<ApprovalResponse> content;
        if (fromLong >= total) {
            content = List.of();
        } else {
            int from = (int) fromLong;
            int to = (int) Math.min(total, fromLong + pageSize);
            content = visible.subList(from, to).stream().map(ApprovalResponse::from).toList();
        }
        int totalPages = pageSize == 0 ? 0 : (int) Math.ceil((double) total / pageSize);
        return PageResponse.of(content, pageNumber, pageSize, total, totalPages);
    }

    @Transactional
    public ApprovalResponse approve(UUID approvalId, String comment,
                                    UserPrincipal principal, String ipAddress) {
        return decide(approvalId, comment, true, principal, ipAddress);
    }

    @Transactional
    public ApprovalResponse reject(UUID approvalId, String comment,
                                   UserPrincipal principal, String ipAddress) {
        String trimmed = comment == null ? "" : comment.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Comment is required when rejecting");
        }
        return decide(approvalId, trimmed, false, principal, ipAddress);
    }

    private ApprovalResponse decide(UUID approvalId, String comment, boolean approve,
                                    UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Approval approval = approvalRepository.findById(approvalId)
                .orElseThrow(() -> new EntityNotFoundException("Approval not found"));
        Document document = approval.getDocument();
        UUID documentCaseId = document != null ? caseId(document) : null;

        if (!accessPolicy.canApprove(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), approval.getId(), documentCaseId,
                    "APPROVAL", "Role cannot approve documents", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (approval.getReviewer() != null && !approval.getReviewer().getId().equals(user.getId())) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), approval.getId(), documentCaseId,
                    "APPROVAL", "Approval assigned to another reviewer", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (document == null || !accessPolicy.canAccessDocument(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(),
                    document != null ? document.getId() : approval.getId(), documentCaseId,
                    "DOCUMENT", "No access to document", ipAddress);
            throw new EntityNotFoundException("Approval not found");
        }
        if (approval.getStatus() != ApprovalStatus.PENDING) {
            throw new ConflictException("Approval has already been decided");
        }

        String trimmedComment = comment == null ? null : comment.trim();
        if (trimmedComment != null && trimmedComment.isEmpty()) {
            trimmedComment = null;
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        approval.setStatus(approve ? ApprovalStatus.APPROVED : ApprovalStatus.REJECTED);
        approval.setComment(trimmedComment);
        approval.setDecidedAt(now);
        approval.setReviewer(user);
        approval = approvalRepository.saveAndFlush(approval);

        DocumentVersion version = approval.getVersion();
        if (document.getCurrentVersion() != null && version != null
                && document.getCurrentVersion().getId().equals(version.getId())) {
            document.setApprovalStatus(approval.getStatus());
            documentRepository.saveAndFlush(document);
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("approvalId", approval.getId().toString());
        details.put("documentId", document.getId().toString());
        if (version != null) {
            details.put("versionId", version.getId().toString());
            details.put("versionNo", version.getVersionNo());
        }
        details.put("status", approval.getStatus().name());
        details.put("commentProvided", trimmedComment != null);
        AuditService.Action action = approve
                ? AuditService.Action.APPROVAL_APPROVED
                : AuditService.Action.APPROVAL_REJECTED;
        auditService.log(action, user.getId(), user.getEmail(), approval.getId(), caseId(document),
                details, ipAddress);

        String decision = approve ? "approved" : "rejected";
        notificationService.create(approval.getRequestedBy(),
                approve ? NotificationService.TYPE_APPROVAL_APPROVED : NotificationService.TYPE_APPROVAL_REJECTED,
                "Document \"" + document.getTitle() + "\" was " + decision, document);
        return ApprovalResponse.from(approval);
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
