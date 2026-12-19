package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.RetentionPolicy;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.repository.RetentionPolicyRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.RetentionPolicyRequest;
import com.legaldms.dmsbackend.web.dto.RetentionPolicyResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RetentionPolicyService {

    private final RetentionPolicyRepository retentionPolicyRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public RetentionPolicyService(RetentionPolicyRepository retentionPolicyRepository,
                                  UserRepository userRepository,
                                  AccessPolicy accessPolicy,
                                  AuditService auditService) {
        this.retentionPolicyRepository = retentionPolicyRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RetentionPolicyResponse> list(UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        if (!accessPolicy.canViewRetentionPolicies(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), null, null,
                    "RETENTION_POLICY", "Cannot view retention policies", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        return retentionPolicyRepository.findAllByOrderByNameAsc().stream()
                .map(RetentionPolicyResponse::from)
                .toList();
    }

    @Transactional
    public RetentionPolicyResponse create(RetentionPolicyRequest request,
                                          UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        requireManagePermission(user, null, ipAddress);
        String name = requireName(request);
        if (request.retentionYears() != null && request.retentionYears() <= 0) {
            throw new IllegalArgumentException("Retention years must be positive");
        }
        if (retentionPolicyRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Retention policy already exists");
        }

        RetentionPolicy policy = new RetentionPolicy();
        policy.setName(name);
        policy.setAppliesTo(normalizeAppliesTo(request.appliesTo()));
        policy.setRetentionYears(request.retentionYears());
        policy.setKeepUntilCaseClosed(Boolean.TRUE.equals(request.keepUntilCaseClosed()));
        policy = retentionPolicyRepository.saveAndFlush(policy);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("retentionPolicyId", policy.getId().toString());
        details.put("name", policy.getName());
        details.put("retentionYears", policy.getRetentionYears());
        details.put("keepUntilCaseClosed", policy.getKeepUntilCaseClosed());
        auditService.log(AuditService.Action.RETENTION_POLICY_CREATED,
                user.getId(), user.getEmail(), "RETENTION_POLICY", policy.getId(), null, details, ipAddress);
        return RetentionPolicyResponse.from(policy);
    }

    @Transactional
    public RetentionPolicyResponse update(UUID policyId, RetentionPolicyRequest request,
                                          UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        RetentionPolicy policy = retentionPolicyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("Retention policy not found"));
        requireManagePermission(user, policy.getId(), ipAddress);
        String name = requireName(request);
        if (request.retentionYears() != null && request.retentionYears() <= 0) {
            throw new IllegalArgumentException("Retention years must be positive");
        }
        if (retentionPolicyRepository.existsByNameIgnoreCaseAndIdNot(name, policyId)) {
            throw new ConflictException("Retention policy already exists");
        }

        policy.setName(name);
        policy.setAppliesTo(normalizeAppliesTo(request.appliesTo()));
        policy.setRetentionYears(request.retentionYears());
        policy.setKeepUntilCaseClosed(Boolean.TRUE.equals(request.keepUntilCaseClosed()));
        policy = retentionPolicyRepository.saveAndFlush(policy);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("retentionPolicyId", policy.getId().toString());
        details.put("name", policy.getName());
        details.put("retentionYears", policy.getRetentionYears());
        details.put("keepUntilCaseClosed", policy.getKeepUntilCaseClosed());
        auditService.log(AuditService.Action.RETENTION_POLICY_UPDATED,
                user.getId(), user.getEmail(), "RETENTION_POLICY", policy.getId(), null, details, ipAddress);
        return RetentionPolicyResponse.from(policy);
    }

    private String requireName(RetentionPolicyRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Retention policy is required");
        }
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        return name;
    }

    private List<DocumentType> normalizeAppliesTo(List<DocumentType> appliesTo) {
        if (appliesTo == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<DocumentType> normalized = new LinkedHashSet<>();
        for (DocumentType type : appliesTo) {
            if (type != null) {
                normalized.add(type);
            }
        }
        return new ArrayList<>(normalized);
    }

    private void requireManagePermission(User user, UUID entityId, String ipAddress) {
        if (!accessPolicy.canManageRetentionPolicies(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), entityId, null,
                    "RETENTION_POLICY", "Role cannot manage retention policies", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }
}
