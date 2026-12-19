package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.UserRole;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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

class ShareServiceTest {

    private static final String IP = "127.0.0.1";

    private DocumentRepository documentRepository;
    private DocumentShareRepository documentShareRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private NotificationService notificationService;
    private ShareService service;

    @BeforeEach
    void setUp() {
        documentRepository = mock(DocumentRepository.class);
        documentShareRepository = mock(DocumentShareRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        notificationService = mock(NotificationService.class);
        service = new ShareService(documentRepository, documentShareRepository, userRepository,
                accessPolicy, auditService, notificationService);
    }

    @Test
    void createSharePersistsAuditsAndNotifiesRecipient() {
        User sharer = user(UserRole.INVESTIGATING_OFFICER, UserStatus.ACTIVE);
        User target = user(UserRole.PROSECUTOR, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(sharer.getId())).thenReturn(Optional.of(sharer));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(sharer, document)).thenReturn(true);
        when(accessPolicy.canManageDocumentShares(sharer, document)).thenReturn(true);
        when(documentShareRepository.findByDocumentAndSharedWith(document, target)).thenReturn(Optional.empty());
        when(documentShareRepository.saveAndFlush(any(DocumentShare.class))).thenAnswer(inv -> {
            DocumentShare share = inv.getArgument(0);
            if (share.getId() == null) {
                share.setId(UUID.randomUUID());
            }
            return share;
        });
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2);

        ShareResponse response = service.createShare(document.getId(),
                new CreateShareRequest(target.getId(), AccessLevel.COMMENT, expiresAt),
                new UserPrincipal(sharer), IP);

        assertThat(response.id()).isNotNull();
        assertThat(response.documentId()).isEqualTo(document.getId());
        assertThat(response.sharedWith().id()).isEqualTo(target.getId());
        assertThat(response.sharedBy().id()).isEqualTo(sharer.getId());
        assertThat(response.access()).isEqualTo(AccessLevel.COMMENT);
        assertThat(response.expiresAt()).isEqualTo(expiresAt);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> detailsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(auditService).log(eq(AuditService.Action.DOCUMENT_SHARED), eq(sharer.getId()),
                eq(sharer.getEmail()), eq(document.getId()), eq(caseEntity.getId()),
                detailsCaptor.capture(), eq(IP));
        assertThat(detailsCaptor.getValue()).containsEntry("sharedWithUserId", target.getId().toString());
        assertThat(detailsCaptor.getValue()).containsEntry("access", "COMMENT");
        verify(notificationService).create(eq(target), eq(NotificationService.TYPE_DOCUMENT_SHARED),
                anyString(), eq(document));
    }

    @Test
    void shareAccessCannotBeUploadOrEdit() {
        User sharer = user(UserRole.INVESTIGATING_OFFICER, UserStatus.ACTIVE);
        User target = user(UserRole.PROSECUTOR, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(sharer.getId())).thenReturn(Optional.of(sharer));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(sharer, document)).thenReturn(true);
        when(accessPolicy.canManageDocumentShares(sharer, document)).thenReturn(true);

        assertThatThrownBy(() -> service.createShare(document.getId(),
                new CreateShareRequest(target.getId(), AccessLevel.EDIT, null),
                new UserPrincipal(sharer), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("VIEW or COMMENT");

        verify(documentShareRepository, never()).saveAndFlush(any());
        verify(notificationService, never()).create(any(), any(), any(), any());
    }

    @Test
    void inaccessibleDocumentShareListingIsNotFoundAndAudited() {
        User user = user(UserRole.PROSECUTOR, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.listShares(document.getId(), new UserPrincipal(user), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Document not found");

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "No access to document", IP);
        verify(documentShareRepository, never()).findByDocumentAndRevokedAtIsNullOrderByCreatedAtDesc(any());
    }

    @Test
    void accessibleDocumentWithoutSharePermissionIsForbiddenAndAudited() {
        User user = user(UserRole.INVESTIGATING_OFFICER, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageDocumentShares(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.listShares(document.getId(), new UserPrincipal(user), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "Insufficient document access", IP);
    }

    @Test
    void revokeShareSetsRevokedAtAndAudits() {
        User manager = user(UserRole.INVESTIGATING_OFFICER, UserStatus.ACTIVE);
        User target = user(UserRole.PROSECUTOR, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        DocumentShare share = new DocumentShare();
        share.setId(UUID.randomUUID());
        share.setDocument(document);
        share.setSharedWith(target);
        share.setSharedBy(manager);
        share.setAccess(AccessLevel.VIEW);
        when(userRepository.findById(manager.getId())).thenReturn(Optional.of(manager));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(manager, document)).thenReturn(true);
        when(accessPolicy.canManageDocumentShares(manager, document)).thenReturn(true);
        when(documentShareRepository.findById(share.getId())).thenReturn(Optional.of(share));

        service.revokeShare(document.getId(), share.getId(), new UserPrincipal(manager), IP);

        assertThat(share.getRevokedAt()).isNotNull();
        verify(documentShareRepository).saveAndFlush(share);
        verify(auditService).log(eq(AuditService.Action.DOCUMENT_SHARE_REVOKED), eq(manager.getId()),
                eq(manager.getEmail()), eq(document.getId()), eq(caseEntity.getId()),
                anyMap(), eq(IP));
    }

    @Test
    void listSharedWithMeMapsDocumentAndSharerInformation() {
        User recipient = user(UserRole.PROSECUTOR, UserStatus.ACTIVE);
        User sharer = user(UserRole.INVESTIGATING_OFFICER, UserStatus.ACTIVE);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        DocumentShare share = new DocumentShare();
        share.setId(UUID.randomUUID());
        share.setDocument(document);
        share.setSharedWith(recipient);
        share.setSharedBy(sharer);
        share.setAccess(AccessLevel.VIEW);
        share.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        when(userRepository.findById(recipient.getId())).thenReturn(Optional.of(recipient));
        when(documentShareRepository.findActiveSharesForUser(eq(recipient), any(OffsetDateTime.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(share), PageRequest.of(0, 20), 1));

        PageResponse<SharedWithMeResponse> page = service.listSharedWithMe(
                new UserPrincipal(recipient), PageRequest.of(0, 20));

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).hasSize(1);
        SharedWithMeResponse item = page.content().get(0);
        assertThat(item.documentId()).isEqualTo(document.getId());
        assertThat(item.documentTitle()).isEqualTo(document.getTitle());
        assertThat(item.caseNumber()).isEqualTo(caseEntity.getCaseNumber());
        assertThat(item.sharedBy().id()).isEqualTo(sharer.getId());
        assertThat(item.access()).isEqualTo(AccessLevel.VIEW);
    }

    private static User user(UserRole role, UserStatus status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "@example.test");
        user.setFullName("Test " + role.name());
        user.setRole(role);
        user.setStatus(status);
        return user;
    }

    private static Case caseEntity() {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-1");
        caseEntity.setTitle("Case title");
        return caseEntity;
    }

    private static Document document(Case caseEntity) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCaseEntity(caseEntity);
        document.setTitle("Document title");
        return document;
    }
}
