package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.CaseMember;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.CaseMemberRepository;
import com.legaldms.dmsbackend.repository.CaseRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.CaseDetailResponse;
import com.legaldms.dmsbackend.web.dto.CaseMemberResponse;
import com.legaldms.dmsbackend.web.dto.CreateCaseRequest;
import com.legaldms.dmsbackend.web.dto.UpdateCaseRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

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

class CaseServiceTest {

    private CaseRepository caseRepository;
    private CaseMemberRepository caseMemberRepository;
    private DocumentRepository documentRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private CaseService caseService;

    @BeforeEach
    void setUp() {
        caseRepository = mock(CaseRepository.class);
        caseMemberRepository = mock(CaseMemberRepository.class);
        documentRepository = mock(DocumentRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        caseService = new CaseService(caseRepository, caseMemberRepository, documentRepository,
                userRepository, accessPolicy, auditService);
    }

    @Test
    void createRejectsDuplicateCaseNumber() {
        User creator = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(creator.getId())).thenReturn(Optional.of(creator));
        when(accessPolicy.canCreateCase(creator)).thenReturn(true);
        when(caseRepository.existsByCaseNumber("CASE-1")).thenReturn(true);

        CreateCaseRequest request = new CreateCaseRequest(
                " CASE-1 ", "Title", null, ClassificationLevel.CONFIDENTIAL, UUID.randomUUID());

        assertThatThrownBy(() -> caseService.create(request, new UserPrincipal(creator), "127.0.0.1"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Case number already exists");
        verify(caseRepository, never()).saveAndFlush(any());
        verify(auditService, never()).log(any(), any(), any(), any(), any(), anyMap(), anyString());
    }

    @Test
    void auditorCannotCreateCaseAndIsAudited() {
        User auditor = user(UserRole.AUDITOR);
        when(userRepository.findById(auditor.getId())).thenReturn(Optional.of(auditor));
        when(accessPolicy.canCreateCase(auditor)).thenReturn(false);

        CreateCaseRequest request = new CreateCaseRequest(
                "CASE-3", "Title", null, ClassificationLevel.PUBLIC, auditor.getId());

        assertThatThrownBy(() -> caseService.create(request, new UserPrincipal(auditor), "127.0.0.1"))
                .isInstanceOf(AccessDeniedException.class);
        verify(caseRepository, never()).saveAndFlush(any());
        verify(auditService).logAccessDenied(eq(auditor.getId()), eq(auditor.getEmail()),
                eq(null), eq(null), eq("CASE"), eq("Role cannot create cases"), eq("127.0.0.1"));
    }

    @Test
    void createCasePersistsAndAuditsWithoutAddingCreatorAsMember() {
        User creator = user(UserRole.FORENSIC_ANALYST);
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(creator.getId())).thenReturn(Optional.of(creator));
        when(accessPolicy.canCreateCase(creator)).thenReturn(true);
        when(caseRepository.existsByCaseNumber("CASE-2")).thenReturn(false);
        when(userRepository.findById(lead.getId())).thenReturn(Optional.of(lead));
        when(caseRepository.saveAndFlush(any(Case.class))).thenAnswer(invocation -> {
            Case c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            c.setCreatedAt(java.time.OffsetDateTime.now());
            c.setUpdatedAt(java.time.OffsetDateTime.now());
            return c;
        });
        when(caseMemberRepository.countByCaseEntity(any())).thenReturn(0L);
        when(documentRepository.countByCaseEntity(any())).thenReturn(0L);
        when(accessPolicy.getCaseAccessLevel(creator, null)).thenReturn(null);

        CreateCaseRequest request = new CreateCaseRequest(
                "CASE-2", "Title", "Description", ClassificationLevel.SECRET, lead.getId());
        CaseDetailResponse response = caseService.create(request, new UserPrincipal(creator), "127.0.0.1");

        verify(caseMemberRepository, never()).save(any());
        assertThat(response.memberCount()).isZero();
        assertThat(response.documentCount()).isZero();
        assertThat(response.accessLevel()).isNull();
        assertThat(response.leadOfficer().id()).isEqualTo(lead.getId());
        assertThat(response.createdBy().id()).isEqualTo(creator.getId());
        assertThat(response.status()).isEqualTo(CaseStatus.UNDER_INVESTIGATION);
        verify(auditService).log(eq(AuditService.Action.CASE_CREATED),
                eq(creator.getId()), eq(creator.getEmail()), any(UUID.class), any(UUID.class),
                anyMap(), eq("127.0.0.1"));
    }

    @Test
    void getDeniesOutsiderAndWritesAccessDeniedAudit() {
        User outsider = user(UserRole.FORENSIC_ANALYST);
        Case caseEntity = existingCase(user(UserRole.INVESTIGATING_OFFICER));
        when(userRepository.findById(outsider.getId())).thenReturn(Optional.of(outsider));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(outsider, caseEntity)).thenReturn(false);

        assertThatThrownBy(() -> caseService.get(caseEntity.getId(), new UserPrincipal(outsider), "127.0.0.1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(
                outsider.getId(), outsider.getEmail(),
                caseEntity.getId(), caseEntity.getId(),
                "CASE", "No access to case", "127.0.0.1");
    }

    @Test
    void readerCannotUpdateCaseAndIsAudited() {
        User viewer = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = existingCase(user(UserRole.INVESTIGATING_OFFICER));
        when(userRepository.findById(viewer.getId())).thenReturn(Optional.of(viewer));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(viewer, caseEntity)).thenReturn(true);
        when(accessPolicy.canEditCaseMetadata(viewer, caseEntity)).thenReturn(false);

        UpdateCaseRequest request = new UpdateCaseRequest("New title", null, null, null, null);

        assertThatThrownBy(() -> caseService.update(caseEntity.getId(), request,
                new UserPrincipal(viewer), "127.0.0.1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(
                viewer.getId(), viewer.getEmail(), caseEntity.getId(), caseEntity.getId(),
                "CASE", "Insufficient case access", "127.0.0.1");
        verify(caseRepository, never()).saveAndFlush(any());
    }

    @Test
    void closingCaseSetsClosedAtAndAuditsChangedFields() {
        User editor = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = existingCase(editor);
        when(userRepository.findById(editor.getId())).thenReturn(Optional.of(editor));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(editor, caseEntity)).thenReturn(true);
        when(accessPolicy.canEditCaseMetadata(editor, caseEntity)).thenReturn(true);
        when(caseRepository.saveAndFlush(any(Case.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accessPolicy.getCaseAccessLevel(editor, caseEntity)).thenReturn(AccessLevel.EDIT);
        when(caseMemberRepository.countByCaseEntity(caseEntity)).thenReturn(2L);
        when(documentRepository.countByCaseEntity(caseEntity)).thenReturn(3L);

        CaseDetailResponse response = caseService.update(caseEntity.getId(),
                new UpdateCaseRequest(null, null, null, CaseStatus.CLOSED, null),
                new UserPrincipal(editor), "127.0.0.1");

        assertThat(response.status()).isEqualTo(CaseStatus.CLOSED);
        assertThat(response.closedAt()).isNotNull();
        assertThat(response.memberCount()).isEqualTo(2L);
        assertThat(response.documentCount()).isEqualTo(3L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> detailsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(auditService).log(eq(AuditService.Action.CASE_UPDATED),
                eq(editor.getId()), eq(editor.getEmail()), eq(caseEntity.getId()), eq(caseEntity.getId()),
                detailsCaptor.capture(), eq("127.0.0.1"));
        assertThat(detailsCaptor.getValue()).containsEntry("status", "CLOSED");
    }

    @Test
    void addingAndUpdatingMemberAuditsAndPersists() {
        User editor = user(UserRole.INVESTIGATING_OFFICER);
        User target = user(UserRole.PROSECUTOR);
        Case caseEntity = existingCase(editor);
        when(userRepository.findById(editor.getId())).thenReturn(Optional.of(editor));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(editor, caseEntity)).thenReturn(true);
        when(accessPolicy.canEditCaseMetadata(editor, caseEntity)).thenReturn(true);
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(caseMemberRepository.findByCaseEntityAndUser(caseEntity, target)).thenReturn(Optional.empty());
        when(caseMemberRepository.save(any(CaseMember.class))).thenAnswer(inv -> inv.getArgument(0));

        CaseMemberResponse added = caseService.upsertMember(caseEntity.getId(), target.getId(),
                AccessLevel.COMMENT, new UserPrincipal(editor), "127.0.0.1");

        assertThat(added.userId()).isEqualTo(target.getId());
        assertThat(added.access()).isEqualTo(AccessLevel.COMMENT);
        verify(auditService).log(eq(AuditService.Action.CASE_MEMBER_ADDED),
                eq(editor.getId()), eq(editor.getEmail()), eq(caseEntity.getId()), eq(caseEntity.getId()),
                anyMap(), eq("127.0.0.1"));

        CaseMember existing = new CaseMember();
        existing.setId(new com.legaldms.dmsbackend.domain.CaseMemberId(caseEntity, target));
        existing.setAccess(AccessLevel.COMMENT);
        existing.setAddedBy(editor);
        when(caseMemberRepository.findByCaseEntityAndUser(caseEntity, target)).thenReturn(Optional.of(existing));
        when(caseMemberRepository.save(existing)).thenReturn(existing);

        CaseMemberResponse updated = caseService.upsertMember(caseEntity.getId(), target.getId(),
                AccessLevel.EDIT, new UserPrincipal(editor), "127.0.0.1");

        assertThat(updated.access()).isEqualTo(AccessLevel.EDIT);
        verify(auditService).log(eq(AuditService.Action.CASE_MEMBER_UPDATED),
                eq(editor.getId()), eq(editor.getEmail()), eq(caseEntity.getId()), eq(caseEntity.getId()),
                anyMap(), eq("127.0.0.1"));
    }

    @Test
    void leadOfficerCannotBeRemovedOrEditedThroughMembers() {
        User editor = user(UserRole.INVESTIGATING_OFFICER);
        User lead = user(UserRole.PROSECUTOR);
        Case caseEntity = existingCase(lead);
        when(userRepository.findById(editor.getId())).thenReturn(Optional.of(editor));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(editor, caseEntity)).thenReturn(true);
        when(accessPolicy.canEditCaseMetadata(editor, caseEntity)).thenReturn(true);
        when(userRepository.findById(lead.getId())).thenReturn(Optional.of(lead));

        assertThatThrownBy(() -> caseService.upsertMember(caseEntity.getId(), lead.getId(),
                AccessLevel.VIEW, new UserPrincipal(editor), "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Lead officer");
        assertThatThrownBy(() -> caseService.removeMember(caseEntity.getId(), lead.getId(),
                new UserPrincipal(editor), "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Lead officer");
        verify(caseMemberRepository, never()).save(any());
    }

    @Test
    void documentListingHidesSecretDocumentsWithoutEditLevelAccess() {
        User viewer = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = existingCase(user(UserRole.INVESTIGATING_OFFICER));
        when(userRepository.findById(viewer.getId())).thenReturn(Optional.of(viewer));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(viewer, caseEntity)).thenReturn(true);
        when(accessPolicy.canAccessSecretDocuments(viewer, caseEntity)).thenReturn(false);
        Pageable pageable = PageRequest.of(0, 20);
        when(documentRepository.findByCaseEntityAndClassificationNot(
                eq(caseEntity), eq(ClassificationLevel.SECRET), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(new Document()), pageable, 1));

        caseService.listDocuments(caseEntity.getId(), pageable, new UserPrincipal(viewer), "127.0.0.1");

        verify(documentRepository).findByCaseEntityAndClassificationNot(
                eq(caseEntity), eq(ClassificationLevel.SECRET), any(Pageable.class));
        verify(documentRepository, never()).findByCaseEntity(eq(caseEntity), any(Pageable.class));
    }

    private User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.test");
        user.setFullName("Test " + role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }

    private Case existingCase(User lead) {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-" + UUID.randomUUID());
        caseEntity.setTitle("Existing case");
        caseEntity.setDescription("Description");
        caseEntity.setClassification(ClassificationLevel.CONFIDENTIAL);
        caseEntity.setStatus(CaseStatus.UNDER_INVESTIGATION);
        caseEntity.setLeadOfficer(lead);
        caseEntity.setCreatedBy(lead);
        caseEntity.setCreatedAt(java.time.OffsetDateTime.now());
        caseEntity.setUpdatedAt(java.time.OffsetDateTime.now());
        return caseEntity;
    }
}
