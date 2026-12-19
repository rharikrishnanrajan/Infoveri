package com.legaldms.dmsbackend.security;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.CaseMember;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.CaseMemberRepository;
import com.legaldms.dmsbackend.repository.DocumentShareRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccessPolicyTest {

    private CaseMemberRepository caseMemberRepository;
    private DocumentShareRepository documentShareRepository;
    private AccessPolicy policy;

    @BeforeEach
    void setUp() {
        caseMemberRepository = mock(CaseMemberRepository.class);
        documentShareRepository = mock(DocumentShareRepository.class);
        policy = new AccessPolicy(caseMemberRepository, documentShareRepository);
    }

    @Test
    void adminCanAccessAndEditEverythingAndManageAdministration() {
        User admin = user(UserRole.ADMIN);
        Case caseEntity = caseEntity(user(UserRole.INVESTIGATING_OFFICER));
        Document document = document(caseEntity, ClassificationLevel.SECRET);

        assertThat(policy.canAccessCase(admin, caseEntity)).isTrue();
        assertThat(policy.getCaseAccessLevel(admin, caseEntity)).isEqualTo(AccessLevel.EDIT);
        assertThat(policy.canEditCaseMetadata(admin, caseEntity)).isTrue();
        assertThat(policy.canAccessDocument(admin, document)).isTrue();
        assertThat(policy.canEditDocumentMetadata(admin, document)).isTrue();
        assertThat(policy.canManageDocumentShares(admin, document)).isTrue();
        assertThat(policy.canManageLegalHold(admin, document)).isTrue();
        assertThat(policy.canApprove(admin)).isTrue();
        assertThat(policy.canManageUsers(admin)).isTrue();
        assertThat(policy.canCreateCase(admin)).isTrue();
        assertThat(policy.canManageDepartments(admin)).isTrue();
        assertThat(policy.canManageRetentionPolicies(admin)).isTrue();
        assertThat(policy.canViewRetentionPolicies(admin)).isTrue();
        assertThat(policy.canViewAuditLog(admin)).isTrue();
        assertThat(policy.canViewReports(admin)).isTrue();
    }

    @Test
    void auditorIsReadOnly() {
        User auditor = user(UserRole.AUDITOR);
        Case caseEntity = caseEntity(user(UserRole.INVESTIGATING_OFFICER));
        Document secretDocument = document(caseEntity, ClassificationLevel.SECRET);

        assertThat(policy.canAccessCase(auditor, caseEntity)).isTrue();
        assertThat(policy.getCaseAccessLevel(auditor, caseEntity)).isEqualTo(AccessLevel.VIEW);
        assertThat(policy.canEditCaseMetadata(auditor, caseEntity)).isFalse();
        assertThat(policy.canManageCaseMembers(auditor, caseEntity)).isFalse();
        assertThat(policy.canUploadToCase(auditor, caseEntity)).isFalse();
        assertThat(policy.canRequestApproval(auditor, caseEntity)).isFalse();
        assertThat(policy.canAccessDocument(auditor, secretDocument)).isTrue();
        assertThat(policy.canCommentOnDocument(auditor, secretDocument)).isFalse();
        assertThat(policy.canUploadDocumentVersion(auditor, secretDocument)).isFalse();
        assertThat(policy.canEditDocumentMetadata(auditor, secretDocument)).isFalse();
        assertThat(policy.canManageDocumentShares(auditor, secretDocument)).isFalse();
        assertThat(policy.canManageLegalHold(auditor, secretDocument)).isFalse();
        assertThat(policy.canApprove(auditor)).isFalse();
        assertThat(policy.canManageUsers(auditor)).isFalse();
        assertThat(policy.canCreateCase(auditor)).isFalse();
        assertThat(policy.canManageRetentionPolicies(auditor)).isFalse();
        assertThat(policy.canViewRetentionPolicies(auditor)).isTrue();
        assertThat(policy.canViewAuditLog(auditor)).isTrue();
        assertThat(policy.canViewReports(auditor)).isTrue();
    }

    @Test
    void leadOfficerHasEditAccessIncludingSecretDocuments() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        Document secretDocument = document(caseEntity, ClassificationLevel.SECRET);

        assertThat(policy.canAccessCase(lead, caseEntity)).isTrue();
        assertThat(policy.getCaseAccessLevel(lead, caseEntity)).isEqualTo(AccessLevel.EDIT);
        assertThat(policy.canManageCaseMembers(lead, caseEntity)).isTrue();
        assertThat(policy.canRequestApproval(lead, caseEntity)).isTrue();
        assertThat(policy.canAccessDocument(lead, secretDocument)).isTrue();
        assertThat(policy.canUploadDocumentVersion(lead, secretDocument)).isTrue();
        assertThat(policy.canEditDocumentMetadata(lead, secretDocument)).isTrue();
        assertThat(policy.canCommentOnDocument(lead, secretDocument)).isTrue();
    }

    @Test
    void caseMemberLevelsControlPermissions() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        Document publicDocument = document(caseEntity, ClassificationLevel.PUBLIC);

        User viewer = member(caseEntity, AccessLevel.VIEW);
        assertThat(policy.canAccessDocument(viewer, publicDocument)).isTrue();
        assertThat(policy.canCommentOnDocument(viewer, publicDocument)).isFalse();
        assertThat(policy.canUploadDocumentVersion(viewer, publicDocument)).isFalse();
        assertThat(policy.canEditDocumentMetadata(viewer, publicDocument)).isFalse();

        User commenter = member(caseEntity, AccessLevel.COMMENT);
        assertThat(policy.canCommentOnDocument(commenter, publicDocument)).isTrue();
        assertThat(policy.canUploadDocumentVersion(commenter, publicDocument)).isFalse();

        User uploader = member(caseEntity, AccessLevel.UPLOAD);
        assertThat(policy.canCommentOnDocument(uploader, publicDocument)).isTrue();
        assertThat(policy.canUploadToCase(uploader, caseEntity)).isTrue();
        assertThat(policy.canUploadDocumentVersion(uploader, publicDocument)).isTrue();
        assertThat(policy.canEditCaseMetadata(uploader, caseEntity)).isFalse();
        assertThat(policy.canEditDocumentMetadata(uploader, publicDocument)).isFalse();
        assertThat(policy.canManageDocumentShares(uploader, publicDocument)).isFalse();
        assertThat(policy.canRequestApproval(uploader, caseEntity)).isFalse();

        User editor = member(caseEntity, AccessLevel.EDIT);
        assertThat(policy.canEditCaseMetadata(editor, caseEntity)).isTrue();
        assertThat(policy.canManageCaseMembers(editor, caseEntity)).isTrue();
        assertThat(policy.canRequestApproval(editor, caseEntity)).isTrue();
        assertThat(policy.canEditDocumentMetadata(editor, publicDocument)).isTrue();
        assertThat(policy.canManageDocumentShares(editor, publicDocument)).isTrue();
        assertThat(policy.canManageLegalHold(editor, publicDocument)).isTrue();
    }

    @Test
    void secretClassificationRequiresEditLevelOrShare() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        Document secretDocument = document(caseEntity, ClassificationLevel.SECRET);

        User viewer = member(caseEntity, AccessLevel.VIEW);
        User commenter = member(caseEntity, AccessLevel.COMMENT);
        User uploader = member(caseEntity, AccessLevel.UPLOAD);
        User editor = member(caseEntity, AccessLevel.EDIT);

        assertThat(policy.canAccessDocument(viewer, secretDocument)).isFalse();
        assertThat(policy.canAccessDocument(commenter, secretDocument)).isFalse();
        assertThat(policy.canAccessDocument(uploader, secretDocument)).isFalse();
        assertThat(policy.canAccessDocument(editor, secretDocument)).isTrue();

        DocumentShare commentShare = share(secretDocument, viewer, AccessLevel.COMMENT);
        when(documentShareRepository.findActiveSharesForDocument(eq(secretDocument), any(OffsetDateTime.class)))
                .thenReturn(List.of(commentShare));

        assertThat(policy.canAccessDocument(viewer, secretDocument)).isTrue();
        assertThat(policy.canCommentOnDocument(viewer, secretDocument)).isTrue();
        assertThat(policy.canUploadDocumentVersion(viewer, secretDocument)).isFalse();
        assertThat(policy.canEditDocumentMetadata(viewer, secretDocument)).isFalse();
    }

    @Test
    void activeShareGrantsReadAndCommentWithoutCaseAccess() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        Document document = document(caseEntity, ClassificationLevel.SECRET);
        User outsider = user(UserRole.FORENSIC_ANALYST);

        assertThat(policy.canAccessCase(outsider, caseEntity)).isFalse();
        assertThat(policy.canAccessDocument(outsider, document)).isFalse();

        DocumentShare viewShare = share(document, outsider, AccessLevel.VIEW);
        when(documentShareRepository.findActiveSharesForDocument(eq(document), any(OffsetDateTime.class)))
                .thenReturn(List.of(viewShare));

        assertThat(policy.canAccessDocument(outsider, document)).isTrue();
        assertThat(policy.canViewDocument(outsider, document)).isTrue();
        assertThat(policy.canCommentOnDocument(outsider, document)).isFalse();
        assertThat(policy.canUploadDocumentVersion(outsider, document)).isFalse();
        assertThat(policy.canEditDocumentMetadata(outsider, document)).isFalse();

        DocumentShare commentShare = share(document, outsider, AccessLevel.COMMENT);
        when(documentShareRepository.findActiveSharesForDocument(eq(document), any(OffsetDateTime.class)))
                .thenReturn(List.of(commentShare));

        assertThat(policy.canCommentOnDocument(outsider, document)).isTrue();
    }

    @Test
    void activeViewShareDoesNotHideCaseCommentPermission() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        Document publicDocument = document(caseEntity, ClassificationLevel.PUBLIC);
        User commenter = member(caseEntity, AccessLevel.COMMENT);

        DocumentShare viewShare = share(publicDocument, commenter, AccessLevel.VIEW);
        when(documentShareRepository.findActiveSharesForDocument(eq(publicDocument), any(OffsetDateTime.class)))
                .thenReturn(List.of(viewShare));

        assertThat(policy.canCommentOnDocument(commenter, publicDocument)).isTrue();
    }

    @Test
    void secretDocumentVisibilityFollowsClassificationGateForListings() {
        User lead = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity(lead);
        User admin = user(UserRole.ADMIN);
        User auditor = user(UserRole.AUDITOR);

        assertThat(policy.canAccessSecretDocuments(admin, caseEntity)).isTrue();
        assertThat(policy.canAccessSecretDocuments(auditor, caseEntity)).isTrue();
        assertThat(policy.canAccessSecretDocuments(lead, caseEntity)).isTrue();

        assertThat(policy.canAccessSecretDocuments(member(caseEntity, AccessLevel.VIEW), caseEntity)).isFalse();
        assertThat(policy.canAccessSecretDocuments(member(caseEntity, AccessLevel.COMMENT), caseEntity)).isFalse();
        assertThat(policy.canAccessSecretDocuments(member(caseEntity, AccessLevel.UPLOAD), caseEntity)).isFalse();
        assertThat(policy.canAccessSecretDocuments(member(caseEntity, AccessLevel.EDIT), caseEntity)).isTrue();
        assertThat(policy.canAccessSecretDocuments(user(UserRole.FORENSIC_ANALYST), caseEntity)).isFalse();
        assertThat(policy.canAccessSecretDocuments(null, caseEntity)).isFalse();
    }

    @Test
    void onlyProsecutorCourtClerkAndAdminCanApprove() {
        assertThat(policy.canApprove(user(UserRole.PROSECUTOR))).isTrue();
        assertThat(policy.canApprove(user(UserRole.COURT_CLERK))).isTrue();
        assertThat(policy.canApprove(user(UserRole.ADMIN))).isTrue();
        assertThat(policy.canApprove(user(UserRole.INVESTIGATING_OFFICER))).isFalse();
        assertThat(policy.canApprove(user(UserRole.FORENSIC_ANALYST))).isFalse();
        assertThat(policy.canApprove(user(UserRole.AUDITOR))).isFalse();
    }

    @Test
    void nullInputsAreDenied() {
        assertThat(policy.canAccessCase(null, null)).isFalse();
        assertThat(policy.canAccessDocument(null, null)).isFalse();
        assertThat(policy.canApprove(null)).isFalse();
        assertThat(policy.canManageUsers(null)).isFalse();
        assertThat(policy.canManageLegalHold(null, null)).isFalse();
        assertThat(policy.canManageRetentionPolicies(null)).isFalse();
        assertThat(policy.canViewRetentionPolicies(null)).isFalse();
        assertThat(policy.canViewAuditLog(null)).isFalse();
    }

    private User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "@example.test");
        user.setFullName(role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }

    private User member(Case caseEntity, AccessLevel level) {
        User user = user(UserRole.INVESTIGATING_OFFICER);
        CaseMember membership = new CaseMember();
        membership.setAccess(level);
        when(caseMemberRepository.findByCaseEntityAndUser(caseEntity, user))
                .thenReturn(Optional.of(membership));
        return user;
    }

    private Case caseEntity(User leadOfficer) {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-" + UUID.randomUUID());
        caseEntity.setTitle("Test case");
        caseEntity.setClassification(ClassificationLevel.CONFIDENTIAL);
        caseEntity.setStatus(CaseStatus.UNDER_INVESTIGATION);
        caseEntity.setLeadOfficer(leadOfficer);
        return caseEntity;
    }

    private Document document(Case caseEntity, ClassificationLevel classification) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCaseEntity(caseEntity);
        document.setTitle("Test document");
        document.setClassification(classification);
        return document;
    }

    private DocumentShare share(Document document, User sharedWith, AccessLevel access) {
        DocumentShare share = new DocumentShare();
        share.setId(UUID.randomUUID());
        share.setDocument(document);
        share.setSharedWith(sharedWith);
        share.setAccess(access);
        return share;
    }
}
