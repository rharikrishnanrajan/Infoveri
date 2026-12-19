package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.AuditLog;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.AuditLogRepository;
import com.legaldms.dmsbackend.repository.AuditVerifyRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.AuditLogResponse;
import com.legaldms.dmsbackend.web.dto.AuditVerifyResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditQueryServiceTest {

    private static final String IP = "127.0.0.1";

    private AuditLogRepository auditLogRepository;
    private AuditVerifyRepository auditVerifyRepository;
    private DocumentRepository documentRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private AuditQueryService service;

    @BeforeEach
    void setUp() {
        auditLogRepository = mock(AuditLogRepository.class);
        auditVerifyRepository = mock(AuditVerifyRepository.class);
        documentRepository = mock(DocumentRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        service = new AuditQueryService(auditLogRepository, auditVerifyRepository, documentRepository,
                userRepository, accessPolicy, auditService);
    }

    @Test
    void nonAuditorListingIsForbiddenAndAudited() {
        User officer = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(officer.getId())).thenReturn(Optional.of(officer));
        when(accessPolicy.canViewAuditLog(officer)).thenReturn(false);

        assertThatThrownBy(() -> service.list(null, null, null, null, null,
                PageRequest.of(0, 20), new UserPrincipal(officer), IP))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Access denied");

        verify(auditService).logAccessDenied(officer.getId(), officer.getEmail(), null, null,
                "AUDIT", "Role cannot view audit log", IP);
        verify(auditLogRepository, never()).findAll(org.mockito.ArgumentMatchers.<Specification<AuditLog>>any(), any(Pageable.class));
    }

    @Test
    void listingEnrichesDocumentIdsAndTitlesAndUsesDefaultSort() {
        User auditor = user(UserRole.AUDITOR);
        when(userRepository.findById(auditor.getId())).thenReturn(Optional.of(auditor));
        when(accessPolicy.canViewAuditLog(auditor)).thenReturn(true);

        UUID docId = UUID.randomUUID();
        UUID approvalId = UUID.randomUUID();
        UUID approvalDocId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        OffsetDateTime occurredAt = OffsetDateTime.parse("2026-12-15T10:30:00Z");

        AuditLog documentLog = auditLog(1L, occurredAt, actorId, "officer@example.test",
                "DOCUMENT_DOWNLOADED", "DOCUMENT", docId, null, Map.of("versionNo", 1));
        AuditLog approvalLog = auditLog(2L, occurredAt.plusMinutes(1), actorId, "prosecutor@example.test",
                "APPROVAL_APPROVED", "APPROVAL", approvalId, null,
                Map.of("documentId", approvalDocId.toString(), "status", "APPROVED"));

        when(auditLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<AuditLog>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(documentLog, approvalLog), PageRequest.of(0, 20), 2));
        when(documentRepository.findAllById(anyIterable()))
                .thenReturn(List.of(document(docId, "FIR 0412"), document(approvalDocId, "Witness statement")));

        UUID userIdFilter = UUID.randomUUID();
        UUID caseIdFilter = UUID.randomUUID();
        OffsetDateTime from = occurredAt.minusDays(7);
        OffsetDateTime to = occurredAt.plusDays(1);

        PageResponse<AuditLogResponse> response = service.list(
                userIdFilter, " APPROVAL_APPROVED ", caseIdFilter, from, to,
                PageRequest.of(0, 20), new UserPrincipal(auditor), IP);

        assertThat(response.totalElements()).isEqualTo(2);
        assertThat(response.content()).hasSize(2);
        AuditLogResponse first = response.content().get(0);
        assertThat(first.documentId()).isEqualTo(docId);
        assertThat(first.documentTitle()).isEqualTo("FIR 0412");
        assertThat(first.details()).containsEntry("versionNo", 1);
        AuditLogResponse second = response.content().get(1);
        assertThat(second.documentId()).isEqualTo(approvalDocId);
        assertThat(second.documentTitle()).isEqualTo("Witness statement");
        assertThat(second.ipAddress()).isEqualTo(IP);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UUID>> idsCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(documentRepository).findAllById(idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactlyElementsOf(
                new LinkedHashSet<>(List.of(docId, approvalDocId)));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogRepository).findAll(org.mockito.ArgumentMatchers.<Specification<AuditLog>>any(), pageableCaptor.capture());
        Sort sort = pageableCaptor.getValue().getSort();
        assertThat(sort.getOrderFor("occurredAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sort.getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void unknownSortFieldIsRejected() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.canViewAuditLog(admin)).thenReturn(true);

        assertThatThrownBy(() -> service.list(null, null, null, null, null,
                PageRequest.of(0, 20, Sort.by("details")), new UserPrincipal(admin), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid sort field");
        verify(auditLogRepository, never()).findAll(org.mockito.ArgumentMatchers.<Specification<AuditLog>>any(), any(Pageable.class));
    }

    @Test
    void reversedRangeIsRejected() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.canViewAuditLog(admin)).thenReturn(true);
        OffsetDateTime from = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime to = from.minusSeconds(1);

        assertThatThrownBy(() -> service.list(null, null, null, from, to,
                PageRequest.of(0, 20), new UserPrincipal(admin), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("'from' must not be after 'to'");
    }

    @Test
    void verifyReturnsChainRepositoryResultForAuditor() {
        User auditor = user(UserRole.AUDITOR);
        when(userRepository.findById(auditor.getId())).thenReturn(Optional.of(auditor));
        when(accessPolicy.canViewAuditLog(auditor)).thenReturn(true);
        when(auditVerifyRepository.verifyChain())
                .thenReturn(new AuditVerifyRepository.ChainVerification(false, 42L));

        AuditVerifyResponse response = service.verify(new UserPrincipal(auditor), IP);

        assertThat(response.isValid()).isFalse();
        assertThat(response.firstBrokenId()).isEqualTo(42L);
    }

    @Test
    void verifyDeniedForOfficerAndAudited() {
        User officer = user(UserRole.INVESTIGATING_OFFICER);
        when(userRepository.findById(officer.getId())).thenReturn(Optional.of(officer));
        when(accessPolicy.canViewAuditLog(officer)).thenReturn(false);

        assertThatThrownBy(() -> service.verify(new UserPrincipal(officer), IP))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Access denied");

        verify(auditService).logAccessDenied(officer.getId(), officer.getEmail(), null, null,
                "AUDIT", "Role cannot view audit log", IP);
        verify(auditVerifyRepository, never()).verifyChain();
    }

    private static User user(UserRole role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role.name().toLowerCase() + "@example.test");
        user.setFullName(role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    private static AuditLog auditLog(Long id, OffsetDateTime occurredAt, UUID userId, String email,
                                     String action, String entityType, UUID entityId, UUID caseId,
                                     Map<String, Object> details) {
        AuditLog log = new AuditLog();
        log.setId(id);
        log.setOccurredAt(occurredAt);
        log.setUserId(userId);
        log.setUserEmail(email);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setCaseId(caseId);
        log.setDetails(details);
        log.setIpAddress(IP);
        log.setPrevHash("prev-hash");
        log.setRowHash("row-hash");
        return log;
    }

    private static com.legaldms.dmsbackend.domain.Document document(UUID id, String title) {
        com.legaldms.dmsbackend.domain.Document document = new com.legaldms.dmsbackend.domain.Document();
        document.setId(id);
        document.setTitle(title);
        return document;
    }
}
