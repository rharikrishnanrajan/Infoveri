package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Approval;
import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.UserRole;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApprovalServiceTest {

    private static final String IP = "127.0.0.1";

    private ApprovalRepository approvalRepository;
    private DocumentRepository documentRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private NotificationService notificationService;
    private ApprovalService service;

    @BeforeEach
    void setUp() {
        approvalRepository = mock(ApprovalRepository.class);
        documentRepository = mock(DocumentRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        notificationService = mock(NotificationService.class);
        service = new ApprovalService(approvalRepository, documentRepository, userRepository,
                accessPolicy, auditService, notificationService);
    }

    @Test
    void requestApprovalPersistsUpdatesDocumentAuditsAndNotifiesReviewer() {
        User requester = user(UserRole.INVESTIGATING_OFFICER);
        User reviewer = user(UserRole.PROSECUTOR);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        DocumentVersion version = version(document);
        document.setCurrentVersion(version);
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));
        when(userRepository.findById(reviewer.getId())).thenReturn(Optional.of(reviewer));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(requester, document)).thenReturn(true);
        when(accessPolicy.canRequestApproval(requester, caseEntity)).thenReturn(true);
        when(accessPolicy.canApprove(reviewer)).thenReturn(true);
        when(accessPolicy.canAccessDocument(reviewer, document)).thenReturn(true);
        when(approvalRepository.existsByDocumentAndVersionAndStatusIn(eq(document), eq(version), any()))
                .thenReturn(false);
        when(approvalRepository.saveAndFlush(any(Approval.class))).thenAnswer(inv -> {
            Approval approval = inv.getArgument(0);
            approval.setId(UUID.randomUUID());
            return approval;
        });
        when(documentRepository.saveAndFlush(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        ApprovalResponse response = service.requestApproval(document.getId(),
                new RequestApprovalRequest(reviewer.getId()), new UserPrincipal(requester), IP);

        assertThat(response.id()).isNotNull();
        assertThat(response.status()).isEqualTo(ApprovalStatus.PENDING);
        assertThat(response.reviewer().id()).isEqualTo(reviewer.getId());
        assertThat(document.getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
        verify(documentRepository).saveAndFlush(document);
        verify(auditService).log(eq(AuditService.Action.APPROVAL_REQUESTED), eq(requester.getId()),
                eq(requester.getEmail()), eq(response.id()), eq(caseEntity.getId()),
                anyMap(), eq(IP));
        verify(notificationService).create(eq(reviewer), eq(NotificationService.TYPE_APPROVAL_REQUESTED),
                anyString(), eq(document));
    }

    @Test
    void requestApprovalWithoutReviewerCreatesUnassignedPendingApproval() {
        User requester = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        document.setCurrentVersion(version(document));
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(requester, document)).thenReturn(true);
        when(accessPolicy.canRequestApproval(requester, caseEntity)).thenReturn(true);
        when(approvalRepository.existsByDocumentAndVersionAndStatusIn(eq(document), any(), any()))
                .thenReturn(false);
        when(approvalRepository.saveAndFlush(any(Approval.class))).thenAnswer(inv -> {
            Approval approval = inv.getArgument(0);
            approval.setId(UUID.randomUUID());
            return approval;
        });
        when(documentRepository.saveAndFlush(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        ApprovalResponse response = service.requestApproval(document.getId(), null,
                new UserPrincipal(requester), IP);

        assertThat(response.reviewer()).isNull();
        assertThat(response.status()).isEqualTo(ApprovalStatus.PENDING);
        verify(notificationService, never()).create(any(), any(), any(), any());
    }

    @Test
    void requestApprovalRejectsExistingPendingOrApproved() {
        User requester = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        DocumentVersion version = version(document);
        document.setCurrentVersion(version);
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(requester, document)).thenReturn(true);
        when(accessPolicy.canRequestApproval(requester, caseEntity)).thenReturn(true);
        when(approvalRepository.existsByDocumentAndVersionAndStatusIn(eq(document), eq(version), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.requestApproval(document.getId(), null,
                new UserPrincipal(requester), IP))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already pending or approved");

        verify(approvalRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectRequiresNonBlankComment() {
        User approver = user(UserRole.PROSECUTOR);

        assertThatThrownBy(() -> service.reject(UUID.randomUUID(), "   ", new UserPrincipal(approver), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Comment is required");
    }

    @Test
    void approvalAssignedToAnotherReviewerIsForbiddenAndAudited() {
        User approver = user(UserRole.PROSECUTOR);
        User assigned = user(UserRole.COURT_CLERK);
        Approval approval = approval(assigned);
        when(userRepository.findById(approver.getId())).thenReturn(Optional.of(approver));
        when(approvalRepository.findById(approval.getId())).thenReturn(Optional.of(approval));
        when(accessPolicy.canApprove(approver)).thenReturn(true);

        assertThatThrownBy(() -> service.approve(approval.getId(), null, new UserPrincipal(approver), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(approver.getId(), approver.getEmail(), approval.getId(),
                approval.getDocument().getCaseEntity().getId(), "APPROVAL",
                "Approval assigned to another reviewer", IP);
        verify(approvalRepository, never()).saveAndFlush(any());
    }

    @Test
    void decidedApprovalCannotBeDecidedAgain() {
        User approver = user(UserRole.PROSECUTOR);
        Approval approval = approval(approver);
        approval.setStatus(ApprovalStatus.APPROVED);
        when(userRepository.findById(approver.getId())).thenReturn(Optional.of(approver));
        when(approvalRepository.findById(approval.getId())).thenReturn(Optional.of(approval));
        when(accessPolicy.canApprove(approver)).thenReturn(true);
        when(accessPolicy.canAccessDocument(approver, approval.getDocument())).thenReturn(true);

        assertThatThrownBy(() -> service.approve(approval.getId(), null, new UserPrincipal(approver), IP))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already been decided");
    }

    @Test
    void approveUpdatesStatusDocumentAuditsAndNotifiesRequester() {
        User approver = user(UserRole.PROSECUTOR);
        User requester = user(UserRole.INVESTIGATING_OFFICER);
        Approval approval = approval(approver);
        approval.setRequestedBy(requester);
        Document document = approval.getDocument();
        document.setCurrentVersion(approval.getVersion());
        when(userRepository.findById(approver.getId())).thenReturn(Optional.of(approver));
        when(approvalRepository.findById(approval.getId())).thenReturn(Optional.of(approval));
        when(accessPolicy.canApprove(approver)).thenReturn(true);
        when(accessPolicy.canAccessDocument(approver, document)).thenReturn(true);
        when(approvalRepository.saveAndFlush(any(Approval.class))).thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.saveAndFlush(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        ApprovalResponse response = service.approve(approval.getId(), "  Looks good  ",
                new UserPrincipal(approver), IP);

        assertThat(response.status()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(response.comment()).isEqualTo("Looks good");
        assertThat(response.decidedAt()).isNotNull();
        assertThat(approval.getDecidedAt()).isNotNull();
        assertThat(document.getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        verify(documentRepository).saveAndFlush(document);
        verify(auditService).log(eq(AuditService.Action.APPROVAL_APPROVED), eq(approver.getId()),
                eq(approver.getEmail()), eq(approval.getId()), eq(document.getCaseEntity().getId()),
                anyMap(), eq(IP));
        verify(notificationService).create(eq(requester), eq(NotificationService.TYPE_APPROVAL_APPROVED),
                anyString(), eq(document));
    }

    @Test
    void pendingListFiltersInaccessibleDocumentsAndPaginates() {
        User approver = user(UserRole.PROSECUTOR);
        Approval visible = approval(null);
        Approval hidden = approval(null);
        visible.setRequestedAt(OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(2));
        hidden.setRequestedAt(OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        when(userRepository.findById(approver.getId())).thenReturn(Optional.of(approver));
        when(accessPolicy.canApprove(approver)).thenReturn(true);
        when(accessPolicy.canAccessDocument(approver, visible.getDocument())).thenReturn(true);
        when(accessPolicy.canAccessDocument(approver, hidden.getDocument())).thenReturn(false);
        when(approvalRepository.findPendingForApprover(approver, ApprovalStatus.PENDING))
                .thenReturn(List.of(visible, hidden));

        PageResponse<ApprovalResponse> page = service.listPending(
                PageRequest.of(0, 1), new UserPrincipal(approver), IP);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(visible.getId());
    }

    @Test
    void nonApproverCannotListPendingQueue() {
        User user = user(UserRole.FORENSIC_ANALYST);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(accessPolicy.canApprove(user)).thenReturn(false);

        assertThatThrownBy(() -> service.listPending(PageRequest.of(0, 20), new UserPrincipal(user), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), null, null,
                "APPROVAL", "Role cannot approve documents", IP);
    }

    private static User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "@example.test");
        user.setFullName("Test " + role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    private static Case caseEntity() {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-1");
        return caseEntity;
    }

    private static Document document(Case caseEntity) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCaseEntity(caseEntity);
        document.setTitle("Document title");
        document.setApprovalStatus(ApprovalStatus.NOT_REQUESTED);
        return document;
    }

    private static DocumentVersion version(Document document) {
        DocumentVersion version = new DocumentVersion();
        version.setId(UUID.randomUUID());
        version.setDocument(document);
        version.setVersionNo(1);
        return version;
    }

    private static Approval approval(User reviewer) {
        Document document = document(caseEntity());
        DocumentVersion version = version(document);
        Approval approval = new Approval();
        approval.setId(UUID.randomUUID());
        approval.setDocument(document);
        approval.setVersion(version);
        approval.setRequestedBy(user(UserRole.INVESTIGATING_OFFICER));
        approval.setReviewer(reviewer);
        approval.setStatus(ApprovalStatus.PENDING);
        approval.setRequestedAt(OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(5));
        return approval;
    }
}
