package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.RetentionPolicy;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.RetentionPolicyRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.RetentionPolicyRequest;
import com.legaldms.dmsbackend.web.dto.RetentionPolicyResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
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

class RetentionPolicyServiceTest {

    private static final String IP = "127.0.0.1";

    private RetentionPolicyRepository retentionPolicyRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private RetentionPolicyService service;

    @BeforeEach
    void setUp() {
        retentionPolicyRepository = mock(RetentionPolicyRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        service = new RetentionPolicyService(retentionPolicyRepository, userRepository,
                accessPolicy, auditService);
    }

    @Test
    void adminCanCreatePolicyAndChangeIsAudited() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.canManageRetentionPolicies(admin)).thenReturn(true);
        when(retentionPolicyRepository.existsByNameIgnoreCase("Seven years")).thenReturn(false);
        when(retentionPolicyRepository.saveAndFlush(any(RetentionPolicy.class))).thenAnswer(inv -> {
            RetentionPolicy policy = inv.getArgument(0);
            policy.setId(UUID.randomUUID());
            policy.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
            return policy;
        });

        RetentionPolicyResponse response = service.create(new RetentionPolicyRequest(
                        "  Seven years  ",
                        Arrays.asList(DocumentType.FIR, null, DocumentType.FIR, DocumentType.MEMO),
                        7,
                        true),
                new UserPrincipal(admin), IP);

        assertThat(response.id()).isNotNull();
        assertThat(response.name()).isEqualTo("Seven years");
        assertThat(response.appliesTo()).containsExactly(DocumentType.FIR, DocumentType.MEMO);
        assertThat(response.retentionYears()).isEqualTo(7);
        assertThat(response.keepUntilCaseClosed()).isTrue();
        verify(auditService).log(eq(AuditService.Action.RETENTION_POLICY_CREATED), eq(admin.getId()),
                eq(admin.getEmail()), eq("RETENTION_POLICY"), eq(response.id()), eq(null),
                org.mockito.ArgumentMatchers.<Map<String, Object>>any(), eq(IP));
    }

    @Test
    void nonAdminCannotCreatePolicyAndDenialIsAudited() {
        User prosecutor = user(UserRole.PROSECUTOR);
        when(userRepository.findById(prosecutor.getId())).thenReturn(Optional.of(prosecutor));
        when(accessPolicy.canManageRetentionPolicies(prosecutor)).thenReturn(false);

        assertThatThrownBy(() -> service.create(new RetentionPolicyRequest("Policy", List.of(), 3, false),
                new UserPrincipal(prosecutor), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(prosecutor.getId(), prosecutor.getEmail(), null, null,
                "RETENTION_POLICY", "Role cannot manage retention policies", IP);
        verify(retentionPolicyRepository, never()).saveAndFlush(any());
    }

    @Test
    void createRejectsDuplicateName() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.canManageRetentionPolicies(admin)).thenReturn(true);
        when(retentionPolicyRepository.existsByNameIgnoreCase("Policy")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new RetentionPolicyRequest("Policy", List.of(), 3, false),
                new UserPrincipal(admin), IP))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        verify(retentionPolicyRepository, never()).saveAndFlush(any());
    }

    @Test
    void createRejectsNonPositiveRetentionYears() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(accessPolicy.canManageRetentionPolicies(admin)).thenReturn(true);

        assertThatThrownBy(() -> service.create(new RetentionPolicyRequest("Policy", List.of(), 0, false),
                new UserPrincipal(admin), IP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void adminCanUpdatePolicyAndChangeIsAudited() {
        User admin = user(UserRole.ADMIN);
        RetentionPolicy policy = policy(admin);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(retentionPolicyRepository.findById(policy.getId())).thenReturn(Optional.of(policy));
        when(accessPolicy.canManageRetentionPolicies(admin)).thenReturn(true);
        when(retentionPolicyRepository.existsByNameIgnoreCaseAndIdNot("Updated", policy.getId()))
                .thenReturn(false);
        when(retentionPolicyRepository.saveAndFlush(any(RetentionPolicy.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        RetentionPolicyResponse response = service.update(policy.getId(),
                new RetentionPolicyRequest("Updated", List.of(DocumentType.JUDGMENT), null, false),
                new UserPrincipal(admin), IP);

        assertThat(response.name()).isEqualTo("Updated");
        assertThat(response.retentionYears()).isNull();
        assertThat(response.keepUntilCaseClosed()).isFalse();
        assertThat(policy.getAppliesTo()).containsExactly(DocumentType.JUDGMENT);
        verify(auditService).log(eq(AuditService.Action.RETENTION_POLICY_UPDATED), eq(admin.getId()),
                eq(admin.getEmail()), eq("RETENTION_POLICY"), eq(policy.getId()), eq(null),
                org.mockito.ArgumentMatchers.<Map<String, Object>>any(), eq(IP));
    }

    @Test
    void updateUnknownPolicyIsNotFound() {
        User admin = user(UserRole.ADMIN);
        UUID id = UUID.randomUUID();
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(retentionPolicyRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(id,
                new RetentionPolicyRequest("Policy", List.of(), 1, false), new UserPrincipal(admin), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Retention policy not found");
    }

    @Test
    void anySignedInUserCanListPolicies() {
        User viewer = user(UserRole.FORENSIC_ANALYST);
        RetentionPolicy policy = policy(viewer);
        when(userRepository.findById(viewer.getId())).thenReturn(Optional.of(viewer));
        when(accessPolicy.canViewRetentionPolicies(viewer)).thenReturn(true);
        when(retentionPolicyRepository.findAllByOrderByNameAsc()).thenReturn(List.of(policy));

        List<RetentionPolicyResponse> result = service.list(new UserPrincipal(viewer), IP);

        assertThat(result).extracting(p -> p.id()).containsExactly(policy.getId());
    }

    @Test
    void listDeniedWhenPolicyRefusesAccess() {
        User viewer = user(UserRole.FORENSIC_ANALYST);
        when(userRepository.findById(viewer.getId())).thenReturn(Optional.of(viewer));
        when(accessPolicy.canViewRetentionPolicies(viewer)).thenReturn(false);

        assertThatThrownBy(() -> service.list(new UserPrincipal(viewer), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).logAccessDenied(viewer.getId(), viewer.getEmail(), null, null,
                "RETENTION_POLICY", "Cannot view retention policies", IP);
        verify(retentionPolicyRepository, never()).findAllByOrderByNameAsc();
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

    private static RetentionPolicy policy(User creator) {
        RetentionPolicy policy = new RetentionPolicy();
        policy.setId(UUID.randomUUID());
        policy.setName("Existing");
        policy.setAppliesTo(List.of(DocumentType.FIR));
        policy.setRetentionYears(5);
        policy.setKeepUntilCaseClosed(true);
        policy.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return policy;
    }
}
