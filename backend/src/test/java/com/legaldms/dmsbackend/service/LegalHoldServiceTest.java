package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.LegalHold;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.LegalHoldRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.LegalHoldRequest;
import com.legaldms.dmsbackend.web.dto.LegalHoldResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LegalHoldServiceTest {

    private static final String IP = "127.0.0.1";

    private LegalHoldRepository legalHoldRepository;
    private DocumentRepository documentRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private LegalHoldService service;

    @BeforeEach
    void setUp() {
        legalHoldRepository = mock(LegalHoldRepository.class);
        documentRepository = mock(DocumentRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        service = new LegalHoldService(legalHoldRepository, documentRepository, userRepository,
                accessPolicy, auditService);
    }

    @Test
    void placePersistsHoldAuditsAndReturnsResponse() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageLegalHold(user, document)).thenReturn(true);
        when(legalHoldRepository.existsByDocumentAndReleasedAtIsNull(document)).thenReturn(false);
        when(legalHoldRepository.saveAndFlush(any(LegalHold.class))).thenAnswer(inv -> {
            LegalHold hold = inv.getArgument(0);
            hold.setId(UUID.randomUUID());
            return hold;
        });

        LegalHoldResponse response = service.place(document.getId(),
                new LegalHoldRequest("  Litigation hold  "), new UserPrincipal(user), IP);

        assertThat(response.id()).isNotNull();
        assertThat(response.documentId()).isEqualTo(document.getId());
        assertThat(response.reason()).isEqualTo("Litigation hold");
        assertThat(response.placedBy().id()).isEqualTo(user.getId());
        assertThat(response.active()).isTrue();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> detailsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(auditService).log(eq(AuditService.Action.LEGAL_HOLD_PLACED), eq(user.getId()),
                eq(user.getEmail()), eq(response.id()), eq(caseEntity.getId()),
                detailsCaptor.capture(), eq(IP));
        assertThat(detailsCaptor.getValue()).containsEntry("documentId", document.getId().toString());
        assertThat(detailsCaptor.getValue()).containsEntry("reason", "Litigation hold");
    }

    @Test
    void placeRejectsDuplicateActiveHold() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        Document document = document(caseEntity());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageLegalHold(user, document)).thenReturn(true);
        when(legalHoldRepository.existsByDocumentAndReleasedAtIsNull(document)).thenReturn(true);

        assertThatThrownBy(() -> service.place(document.getId(),
                new LegalHoldRequest("Reason"), new UserPrincipal(user), IP))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already has an active legal hold");

        verify(legalHoldRepository, never()).saveAndFlush(any());
        verify(auditService, never()).log(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void inaccessibleDocumentIsNotFoundAndAudited() {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.place(document.getId(),
                new LegalHoldRequest("Reason"), new UserPrincipal(user), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Document not found");

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "No access to document", IP);
    }

    @Test
    void nonManagerCannotPlaceHoldAndIsAudited() {
        User user = user(UserRole.FORENSIC_ANALYST);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageLegalHold(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.place(document.getId(),
                new LegalHoldRequest("Reason"), new UserPrincipal(user), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "Insufficient document access", IP);
        verify(legalHoldRepository, never()).saveAndFlush(any());
    }

    @Test
    void releaseMarksHoldReleasedAndAudits() {
        User user = user(UserRole.ADMIN);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        LegalHold hold = new LegalHold();
        hold.setId(UUID.randomUUID());
        hold.setDocument(document);
        hold.setReason("Hold");
        hold.setPlacedBy(user);
        hold.setPlacedAt(OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageLegalHold(user, document)).thenReturn(true);
        when(legalHoldRepository.findByDocumentAndReleasedAtIsNull(document)).thenReturn(Optional.of(hold));

        service.release(document.getId(), new UserPrincipal(user), IP);

        assertThat(hold.getReleasedAt()).isNotNull();
        assertThat(hold.getReleasedBy()).isSameAs(user);
        verify(legalHoldRepository).saveAndFlush(hold);
        verify(auditService).log(eq(AuditService.Action.LEGAL_HOLD_RELEASED), eq(user.getId()),
                eq(user.getEmail()), eq(hold.getId()), eq(caseEntity.getId()), org.mockito.ArgumentMatchers.<Map<String, Object>>any(), eq(IP));
    }

    @Test
    void releaseWithoutActiveHoldIsNotFound() {
        User user = user(UserRole.ADMIN);
        Document document = document(caseEntity());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canManageLegalHold(user, document)).thenReturn(true);
        when(legalHoldRepository.findByDocumentAndReleasedAtIsNull(document)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.release(document.getId(), new UserPrincipal(user), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("No active legal hold");

        verify(legalHoldRepository, never()).saveAndFlush(any());
    }

    @Test
    void activeHoldListFiltersInaccessibleDocuments() {
        User user = user(UserRole.PROSECUTOR);
        Document visibleDocument = document(caseEntity());
        Document hiddenDocument = document(caseEntity());
        LegalHold visible = hold(visibleDocument, user);
        LegalHold hidden = hold(hiddenDocument, user());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(legalHoldRepository.findByReleasedAtIsNullOrderByPlacedAtDesc())
                .thenReturn(List.of(visible, hidden));
        when(accessPolicy.canAccessDocument(user, visibleDocument)).thenReturn(true);
        when(accessPolicy.canAccessDocument(user, hiddenDocument)).thenReturn(false);

        List<LegalHoldResponse> result = service.listActive(new UserPrincipal(user));

        assertThat(result).extracting(h -> h.id()).containsExactly(visible.getId());
    }

    private static User user() {
        return user(UserRole.ADMIN);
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
        return document;
    }

    private static LegalHold hold(Document document, User placedBy) {
        LegalHold hold = new LegalHold();
        hold.setId(UUID.randomUUID());
        hold.setDocument(document);
        hold.setReason("Hold");
        hold.setPlacedBy(placedBy);
        hold.setPlacedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return hold;
    }
}
