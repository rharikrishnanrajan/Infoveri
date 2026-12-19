package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.LegalHold;
import com.legaldms.dmsbackend.domain.RetentionPolicy;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.repository.CaseRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.DocumentVersionRepository;
import com.legaldms.dmsbackend.repository.LegalHoldRepository;
import com.legaldms.dmsbackend.repository.RetentionPolicyRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.SignatureVerifier;
import com.legaldms.dmsbackend.web.dto.DocumentDetailResponse;
import com.legaldms.dmsbackend.web.dto.DocumentPermissionsResponse;
import com.legaldms.dmsbackend.web.dto.DocumentVersionResponse;
import com.legaldms.dmsbackend.web.dto.LegalHoldSummaryResponse;
import com.legaldms.dmsbackend.web.dto.RetentionPolicyRefResponse;
import com.legaldms.dmsbackend.web.dto.SignVersionRequest;
import com.legaldms.dmsbackend.web.dto.UpdateDocumentRequest;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Transactional document metadata/version persistence. File I/O and storage
 * calls are orchestrated by {@link DocumentService} outside these transactions.
 */
@Service
public class DocumentPersistenceService {

    private final UserRepository userRepository;
    private final CaseRepository caseRepository;
    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final RetentionPolicyRepository retentionPolicyRepository;
    private final LegalHoldRepository legalHoldRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public DocumentPersistenceService(UserRepository userRepository,
                                      CaseRepository caseRepository,
                                      DocumentRepository documentRepository,
                                      DocumentVersionRepository documentVersionRepository,
                                      RetentionPolicyRepository retentionPolicyRepository,
                                      LegalHoldRepository legalHoldRepository,
                                      AccessPolicy accessPolicy,
                                      AuditService auditService) {
        this.userRepository = userRepository;
        this.caseRepository = caseRepository;
        this.documentRepository = documentRepository;
        this.documentVersionRepository = documentVersionRepository;
        this.retentionPolicyRepository = retentionPolicyRepository;
        this.legalHoldRepository = legalHoldRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public NewUploadContext prepareNewUpload(UUID caseId, UUID retentionPolicyId,
                                             ClassificationLevel classification,
                                             UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Case caseEntity = caseRepository.findById(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Case not found"));
        if (!accessPolicy.canAccessCase(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "No access to case", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (!accessPolicy.canUploadToCase(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "Insufficient case access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (classification == ClassificationLevel.SECRET
                && !accessPolicy.canAccessSecretDocuments(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "Insufficient classification access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (retentionPolicyId != null) {
            retentionPolicyRepository.findById(retentionPolicyId)
                    .orElseThrow(() -> new EntityNotFoundException("Retention policy not found"));
        }
        return new NewUploadContext(caseEntity.getId(), user.getId(), user.getEmail());
    }

    @Transactional
    public DocumentDetailResponse commitNewDocument(NewDocumentCommand command) {
        User user = requireUser(command.userId());
        Case caseEntity = caseRepository.findById(command.caseId())
                .orElseThrow(() -> new EntityNotFoundException("Case not found"));
        if (!accessPolicy.canUploadToCase(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "Insufficient case access", command.ipAddress());
            throw new AccessDeniedException("Access denied");
        }
        if (command.classification() == ClassificationLevel.SECRET
                && !accessPolicy.canAccessSecretDocuments(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "Insufficient classification access", command.ipAddress());
            throw new AccessDeniedException("Access denied");
        }
        RetentionPolicy retentionPolicy = null;
        if (command.retentionPolicyId() != null) {
            retentionPolicy = retentionPolicyRepository.findById(command.retentionPolicyId())
                    .orElseThrow(() -> new EntityNotFoundException("Retention policy not found"));
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Document document = new Document();
        document.setId(command.documentId());
        document.setCaseEntity(caseEntity);
        document.setDocType(command.docType());
        document.setTitle(command.title().trim());
        document.setClassification(command.classification());
        document.setTags(normalizeTags(command.tags()));
        document.setExtractedText(command.classification() == ClassificationLevel.SECRET
                ? null : command.extractedText());
        document.setApprovalStatus(ApprovalStatus.NOT_REQUESTED);
        document.setRetentionPolicy(retentionPolicy);
        document.setCreatedBy(user);
        document.setCreatedAt(now);
        document.setUpdatedAt(now);
        document = documentRepository.saveAndFlush(document);

        DocumentVersion version = new DocumentVersion();
        version.setId(command.versionId());
        version.setDocument(document);
        version.setVersionNo(1);
        version.setStoragePath(command.storagePath());
        version.setFileName(command.fileName());
        version.setMimeType(command.mimeType());
        version.setSizeBytes(command.sizeBytes());
        version.setSha256(command.sha256());
        version.setUploadedBy(user);
        version.setUploadedAt(now);
        version = documentVersionRepository.saveAndFlush(version);

        document.setCurrentVersion(version);
        document = documentRepository.saveAndFlush(document);
        return toDetail(document, activeHoldResponse(document), permissionsFor(user, document));
    }

    @Transactional(readOnly = true)
    public VersionUploadContext prepareVersionUpload(UUID documentId, UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        if (!accessPolicy.canUploadDocumentVersion(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        int nextVersion = documentVersionRepository.findFirstByDocumentOrderByVersionNoDesc(document)
                .map(v -> v.getVersionNo() + 1)
                .orElse(1);
        return new VersionUploadContext(document.getId(), caseId(document), nextVersion,
                document.getClassification(), user.getId(), user.getEmail());
    }

    @Transactional
    public DocumentVersionResponse commitNewVersion(NewVersionCommand command) {
        User user = requireUser(command.userId());
        Document document = documentRepository.findByIdForUpdate(command.documentId())
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, command.ipAddress());
        if (!accessPolicy.canUploadDocumentVersion(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", command.ipAddress());
            throw new AccessDeniedException("Access denied");
        }

        int latestVersionNo = documentVersionRepository.findFirstByDocumentOrderByVersionNoDesc(document)
                .map(DocumentVersion::getVersionNo)
                .orElse(0);
        if (latestVersionNo + 1 != command.expectedVersionNo()) {
            throw new ConflictException("Document was updated concurrently; retry the upload");
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        DocumentVersion version = new DocumentVersion();
        version.setId(command.versionId());
        version.setDocument(document);
        version.setVersionNo(command.expectedVersionNo());
        version.setStoragePath(command.storagePath());
        version.setFileName(command.fileName());
        version.setMimeType(command.mimeType());
        version.setSizeBytes(command.sizeBytes());
        version.setSha256(command.sha256());
        version.setUploadedBy(user);
        version.setUploadedAt(now);
        version = documentVersionRepository.saveAndFlush(version);

        document.setCurrentVersion(version);
        document.setExtractedText(document.getClassification() == ClassificationLevel.SECRET
                ? null : command.extractedText());
        document.setApprovalStatus(ApprovalStatus.NOT_REQUESTED);
        documentRepository.saveAndFlush(document);
        return DocumentVersionResponse.from(version);
    }

    @Transactional(readOnly = true)
    public DocumentDetailResponse getDocument(UUID documentId, UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        return toDetail(document, activeHoldResponse(document), permissionsFor(user, document));
    }

    @Transactional
    public DocumentDetailResponse updateDocument(UUID documentId, UpdateDocumentRequest request,
                                                 UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        if (!accessPolicy.canEditDocumentMetadata(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }

        Map<String, Object> changed = new LinkedHashMap<>();
        if (request.title() != null) {
            String title = request.title().trim();
            if (title.isEmpty()) {
                throw new IllegalArgumentException("Title must not be blank");
            }
            if (!title.equals(document.getTitle())) {
                document.setTitle(title);
                changed.put("title", title);
            }
        }
        if (request.docType() != null && request.docType() != document.getDocType()) {
            document.setDocType(request.docType());
            changed.put("docType", request.docType().name());
        }
        if (request.classification() != null && request.classification() != document.getClassification()) {
            document.setClassification(request.classification());
            changed.put("classification", request.classification().name());
            if (request.classification() == ClassificationLevel.SECRET) {
                document.setExtractedText(null);
            }
        }
        if (request.tags() != null) {
            List<String> tags = normalizeTags(request.tags());
            if (!Objects.equals(tags, document.getTags())) {
                document.setTags(tags);
                changed.put("tags", tags);
            }
        }

        document = documentRepository.saveAndFlush(document);
        if (!changed.isEmpty()) {
            auditService.log(AuditService.Action.DOCUMENT_UPDATED,
                    user.getId(), user.getEmail(), "DOCUMENT", document.getId(), caseId(document),
                    changed, ipAddress);
        }
        return toDetail(document, activeHoldResponse(document), permissionsFor(user, document));
    }

    @Transactional
    public DocumentDetailResponse updateRetentionPolicy(UUID documentId, UUID retentionPolicyId,
                                                        UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        if (!accessPolicy.canEditDocumentMetadata(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }

        RetentionPolicy policy = null;
        if (retentionPolicyId != null) {
            policy = retentionPolicyRepository.findById(retentionPolicyId)
                    .orElseThrow(() -> new EntityNotFoundException("Retention policy not found"));
        }
        UUID currentPolicyId = document.getRetentionPolicy() != null
                ? document.getRetentionPolicy().getId() : null;
        UUID newPolicyId = policy != null ? policy.getId() : null;
        if (!Objects.equals(currentPolicyId, newPolicyId)) {
            document.setRetentionPolicy(policy);
            document = documentRepository.saveAndFlush(document);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("documentId", document.getId().toString());
            details.put("retentionPolicyId", newPolicyId != null ? newPolicyId.toString() : null);
            if (policy != null) {
                details.put("retentionPolicyName", policy.getName());
            }
            auditService.log(AuditService.Action.DOCUMENT_UPDATED,
                    user.getId(), user.getEmail(), "DOCUMENT", document.getId(), caseId(document),
                    details, ipAddress);
        }
        return toDetail(document, activeHoldResponse(document), permissionsFor(user, document));
    }

    @Transactional(readOnly = true)
    public List<DocumentVersionResponse> listVersions(UUID documentId, UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        return documentVersionRepository.findByDocumentOrderByVersionNoDesc(document).stream()
                .map(DocumentVersionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VersionSnapshot getVersionSnapshot(UUID documentId, UUID versionId,
                                              UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        DocumentVersion version = documentVersionRepository.findById(versionId)
                .filter(v -> v.getDocument() != null && documentId.equals(v.getDocument().getId()))
                .orElseThrow(() -> new EntityNotFoundException("Document version not found"));
        return new VersionSnapshot(
                document.getId(),
                version.getId(),
                version.getVersionNo(),
                caseId(document),
                version.getStoragePath(),
                version.getFileName(),
                version.getMimeType(),
                version.getSizeBytes(),
                version.getSha256(),
                user.getId(),
                user.getEmail()
        );
    }

    @Transactional
    public DocumentVersionResponse signVersion(UUID documentId, UUID versionId,
                                               SignVersionRequest request,
                                               UUID userId, String ipAddress) {
        User user = requireUser(userId);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new EntityNotFoundException("Document not found"));
        requireDocumentAccess(user, document, ipAddress);
        if (!accessPolicy.canUploadDocumentVersion(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "Insufficient document access", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        DocumentVersion version = documentVersionRepository.findById(versionId)
                .filter(v -> v.getDocument() != null && documentId.equals(v.getDocument().getId()))
                .orElseThrow(() -> new EntityNotFoundException("Document version not found"));
        if (user.getSigningPublicKey() == null || user.getSigningPublicKey().isBlank()) {
            throw new IllegalArgumentException("No signing public key configured");
        }

        String normalizedAlgorithm = SignatureVerifier.normalizeAlgorithm(request.algorithm());
        boolean valid = SignatureVerifier.verify(user.getSigningPublicKey(), version.getSha256(),
                normalizedAlgorithm, request.signatureBase64());
        if (!valid) {
            throw new IllegalArgumentException("Invalid signature");
        }

        version.setSignature(request.signatureBase64().trim());
        version.setSignedBy(user);
        version.setSignedAt(OffsetDateTime.now(ZoneOffset.UTC));
        version = documentVersionRepository.saveAndFlush(version);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("documentId", document.getId().toString());
        details.put("versionId", version.getId().toString());
        details.put("versionNo", version.getVersionNo());
        details.put("sha256", version.getSha256());
        details.put("algorithm", normalizedAlgorithm);
        auditService.log(AuditService.Action.DOCUMENT_SIGNED,
                user.getId(), user.getEmail(), "DOCUMENT", document.getId(), caseId(document),
                details, ipAddress);
        return DocumentVersionResponse.from(version);
    }

    private Document requireDocumentAccess(User user, Document document, String ipAddress) {
        if (!accessPolicy.canAccessDocument(user, document)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), document.getId(), caseId(document),
                    "DOCUMENT", "No access to document", ipAddress);
            throw new EntityNotFoundException("Document not found");
        }
        return document;
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }

    private LegalHoldSummaryResponse activeHoldResponse(Document document) {
        return legalHoldRepository.findByDocumentAndReleasedAtIsNull(document)
                .map(LegalHoldSummaryResponse::from)
                .orElse(null);
    }

    private DocumentPermissionsResponse permissionsFor(User user, Document document) {
        boolean canView = accessPolicy.canViewDocument(user, document);
        boolean canUpload = accessPolicy.canUploadDocumentVersion(user, document);
        boolean canRequestApproval = accessPolicy.canAccessCase(user, document.getCaseEntity())
                && accessPolicy.canRequestApproval(user, document.getCaseEntity());
        return new DocumentPermissionsResponse(
                canView,
                canView,
                accessPolicy.canCommentOnDocument(user, document),
                canUpload,
                accessPolicy.canEditDocumentMetadata(user, document),
                canUpload,
                accessPolicy.canManageDocumentShares(user, document),
                canRequestApproval
        );
    }

    private DocumentDetailResponse toDetail(Document document, LegalHoldSummaryResponse activeHold,
                                            DocumentPermissionsResponse permissions) {
        return DocumentDetailResponse.from(document, activeHold, permissions);
    }

    private UUID caseId(Document document) {
        return document.getCaseEntity() != null ? document.getCaseEntity().getId() : null;
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null) {
                String trimmed = tag.trim();
                if (!trimmed.isEmpty()) {
                    normalized.add(trimmed);
                }
            }
        }
        return new ArrayList<>(normalized);
    }

    public record NewUploadContext(UUID caseId, UUID userId, String userEmail) {
    }

    public record NewDocumentCommand(
            UUID documentId,
            UUID versionId,
            UUID caseId,
            UUID userId,
            String ipAddress,
            DocumentType docType,
            String title,
            ClassificationLevel classification,
            List<String> tags,
            UUID retentionPolicyId,
            String storagePath,
            String fileName,
            String mimeType,
            long sizeBytes,
            String sha256,
            String extractedText
    ) {
    }

    public record VersionUploadContext(
            UUID documentId,
            UUID caseId,
            int versionNo,
            ClassificationLevel classification,
            UUID userId,
            String userEmail
    ) {
    }

    public record NewVersionCommand(
            UUID documentId,
            UUID versionId,
            int expectedVersionNo,
            UUID userId,
            String ipAddress,
            String storagePath,
            String fileName,
            String mimeType,
            long sizeBytes,
            String sha256,
            String extractedText
    ) {
    }

    public record VersionSnapshot(
            UUID documentId,
            UUID versionId,
            Integer versionNo,
            UUID caseId,
            String storagePath,
            String fileName,
            String mimeType,
            Long sizeBytes,
            String sha256,
            UUID userId,
            String userEmail
    ) {
    }
}
