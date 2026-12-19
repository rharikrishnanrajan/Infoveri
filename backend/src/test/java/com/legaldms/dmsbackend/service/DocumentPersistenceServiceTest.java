package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.repository.CaseRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.DocumentVersionRepository;
import com.legaldms.dmsbackend.repository.LegalHoldRepository;
import com.legaldms.dmsbackend.repository.RetentionPolicyRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.web.dto.DocumentVersionResponse;
import com.legaldms.dmsbackend.web.dto.SignVersionRequest;
import com.legaldms.dmsbackend.web.dto.UpdateDocumentRequest;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DocumentPersistenceServiceTest {

    private static final String IP = "127.0.0.1";

    private UserRepository userRepository;
    private CaseRepository caseRepository;
    private DocumentRepository documentRepository;
    private DocumentVersionRepository documentVersionRepository;
    private RetentionPolicyRepository retentionPolicyRepository;
    private LegalHoldRepository legalHoldRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private DocumentPersistenceService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        caseRepository = mock(CaseRepository.class);
        documentRepository = mock(DocumentRepository.class);
        documentVersionRepository = mock(DocumentVersionRepository.class);
        retentionPolicyRepository = mock(RetentionPolicyRepository.class);
        legalHoldRepository = mock(LegalHoldRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        service = new DocumentPersistenceService(userRepository, caseRepository, documentRepository,
                documentVersionRepository, retentionPolicyRepository, legalHoldRepository,
                accessPolicy, auditService);
    }

    @Test
    void uploadMemberCannotCreateSecretDocument() {
        User uploader = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        when(userRepository.findById(uploader.getId())).thenReturn(Optional.of(uploader));
        when(caseRepository.findById(caseEntity.getId())).thenReturn(Optional.of(caseEntity));
        when(accessPolicy.canAccessCase(uploader, caseEntity)).thenReturn(true);
        when(accessPolicy.canUploadToCase(uploader, caseEntity)).thenReturn(true);
        when(accessPolicy.canAccessSecretDocuments(uploader, caseEntity)).thenReturn(false);

        assertThatThrownBy(() -> service.prepareNewUpload(caseEntity.getId(), null,
                ClassificationLevel.SECRET, uploader.getId(), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(uploader.getId(), uploader.getEmail(),
                caseEntity.getId(), caseEntity.getId(), "CASE",
                "Insufficient classification access", IP);
    }

    @Test
    void inaccessibleDocumentIsNotFoundAndAudited() {
        User user = user(UserRole.PROSECUTOR);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity, user);
        UUID versionId = UUID.randomUUID();
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.getVersionSnapshot(document.getId(), versionId, user.getId(), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Document not found");

        verify(auditService).logAccessDenied(user.getId(), user.getEmail(),
                document.getId(), caseEntity.getId(), "DOCUMENT", "No access to document", IP);
        verifyNoInteractions(documentVersionRepository);
    }

    @Test
    void metadataEditRequiresEditAccessAndAuditsDenial() {
        User user = user(UserRole.PROSECUTOR);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity, user);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canEditDocumentMetadata(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.updateDocument(document.getId(),
                new UpdateDocumentRequest("New title", null, null, null), user.getId(), IP))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(document.getTitle()).isEqualTo("Original title");
        verify(documentRepository, never()).saveAndFlush(any());
        verify(auditService).logAccessDenied(user.getId(), user.getEmail(),
                document.getId(), caseEntity.getId(), "DOCUMENT", "Insufficient document access", IP);
        verify(auditService, never()).log(any(), any(), any(), any(), any(), anyMap(), any());
    }

    @Test
    void signatureIsVerifiedBeforeSavingAndAudited() throws Exception {
        KeyPair keys = rsaKeys();
        User signer = user(UserRole.PROSECUTOR);
        signer.setSigningPublicKey(pem(keys));
        String fingerprint = "a".repeat(64);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity, signer);
        DocumentVersion version = version(document, signer, fingerprint);
        String signature = sign(keys, fingerprint);
        when(userRepository.findById(signer.getId())).thenReturn(Optional.of(signer));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(signer, document)).thenReturn(true);
        when(accessPolicy.canUploadDocumentVersion(signer, document)).thenReturn(true);
        when(documentVersionRepository.findById(version.getId())).thenReturn(Optional.of(version));
        when(documentVersionRepository.saveAndFlush(version)).thenReturn(version);

        DocumentVersionResponse response = service.signVersion(document.getId(), version.getId(),
                new SignVersionRequest(signature, "RS256"), signer.getId(), IP);

        assertThat(version.getSignature()).isEqualTo(signature);
        assertThat(version.getSignedBy()).isSameAs(signer);
        assertThat(version.getSignedAt()).isNotNull();
        assertThat(response.signed()).isTrue();
        assertThat(response.signature()).isEqualTo(signature);
        assertThat(response.signedBy().id()).isEqualTo(signer.getId());
        verify(documentVersionRepository).saveAndFlush(version);
        verify(auditService).log(eq(AuditService.Action.DOCUMENT_SIGNED), eq(signer.getId()),
                eq(signer.getEmail()), eq("DOCUMENT"), eq(document.getId()), eq(caseEntity.getId()),
                anyMap(), eq(IP));
    }

    @Test
    void invalidSignatureIsRejectedWithoutSavingOrAuditingSignature() throws Exception {
        KeyPair keys = rsaKeys();
        User signer = user(UserRole.PROSECUTOR);
        signer.setSigningPublicKey(pem(keys));
        String fingerprint = "b".repeat(64);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity, signer);
        DocumentVersion version = version(document, signer, fingerprint);
        String signatureFromOtherKey = sign(rsaKeys(), fingerprint);
        when(userRepository.findById(signer.getId())).thenReturn(Optional.of(signer));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(signer, document)).thenReturn(true);
        when(accessPolicy.canUploadDocumentVersion(signer, document)).thenReturn(true);
        when(documentVersionRepository.findById(version.getId())).thenReturn(Optional.of(version));

        assertThatThrownBy(() -> service.signVersion(document.getId(), version.getId(),
                new SignVersionRequest(signatureFromOtherKey, "SHA256withRSA"), signer.getId(), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid signature");

        assertThat(version.getSignature()).isNull();
        assertThat(version.getSignedBy()).isNull();
        verify(documentVersionRepository, never()).saveAndFlush(any());
        verify(auditService, never()).log(any(), any(), any(), any(), any(), anyMap(), any());
    }

    @Test
    void newVersionResetsApprovalStatus() {
        User uploader = user(UserRole.INVESTIGATING_OFFICER);
        Case caseEntity = caseEntity();
        Document document = document(caseEntity, uploader);
        document.setApprovalStatus(ApprovalStatus.APPROVED);
        DocumentVersion newVersion = new DocumentVersion();
        newVersion.setId(UUID.randomUUID());
        when(userRepository.findById(uploader.getId())).thenReturn(Optional.of(uploader));
        when(documentRepository.findByIdForUpdate(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(uploader, document)).thenReturn(true);
        when(accessPolicy.canUploadDocumentVersion(uploader, document)).thenReturn(true);
        when(documentVersionRepository.findFirstByDocumentOrderByVersionNoDesc(document))
                .thenReturn(Optional.of(version(document, uploader, "a".repeat(64))));
        when(documentVersionRepository.saveAndFlush(any(DocumentVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.saveAndFlush(any(Document.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentPersistenceService.NewVersionCommand command = new DocumentPersistenceService.NewVersionCommand(
                document.getId(), newVersion.getId(), 2, uploader.getId(), IP,
                caseEntity.getId() + "/" + document.getId() + "/v2.ive",
                "sample.txt", "text/plain", 12L, "b".repeat(64), "extracted");

        DocumentVersionResponse response = service.commitNewVersion(command);

        assertThat(response.id()).isEqualTo(newVersion.getId());
        assertThat(document.getApprovalStatus()).isEqualTo(ApprovalStatus.NOT_REQUESTED);
        verify(documentRepository).saveAndFlush(document);
        verify(auditService, never()).log(any(), any(), any(), any(), any(), anyMap(), any());
    }

    private static User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(role);
        return user;
    }

    private static Case caseEntity() {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-1");
        caseEntity.setTitle("Case title");
        caseEntity.setClassification(ClassificationLevel.CONFIDENTIAL);
        return caseEntity;
    }

    private static Document document(Case caseEntity, User creator) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCaseEntity(caseEntity);
        document.setDocType(DocumentType.MEMO);
        document.setTitle("Original title");
        document.setClassification(ClassificationLevel.CONFIDENTIAL);
        document.setTags(List.of());
        document.setApprovalStatus(ApprovalStatus.NOT_REQUESTED);
        document.setCreatedBy(creator);
        return document;
    }

    private static DocumentVersion version(Document document, User uploader, String sha256) {
        DocumentVersion version = new DocumentVersion();
        version.setId(UUID.randomUUID());
        version.setDocument(document);
        version.setVersionNo(1);
        version.setStoragePath(document.getCaseEntity().getId() + "/" + document.getId() + "/v1.ive");
        version.setFileName("sample.txt");
        version.setMimeType("text/plain");
        version.setSizeBytes(12L);
        version.setSha256(sha256);
        version.setUploadedBy(uploader);
        version.setUploadedAt(OffsetDateTime.now());
        return version;
    }

    private static KeyPair rsaKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static String sign(KeyPair keys, String fingerprint) throws Exception {
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(keys.getPrivate());
        signer.update(fingerprint.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(signer.sign());
    }

    private static String pem(KeyPair keys) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(keys.getPublic().getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----";
    }
}
