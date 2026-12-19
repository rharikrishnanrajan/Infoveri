package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.CaseMember;
import com.legaldms.dmsbackend.domain.CaseMemberId;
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
import com.legaldms.dmsbackend.web.dto.CaseSummaryResponse;
import com.legaldms.dmsbackend.web.dto.CreateCaseRequest;
import com.legaldms.dmsbackend.web.dto.DocumentSummaryResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.UpdateCaseRequest;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class CaseService {

    private static final Set<String> CASE_SORT_FIELDS = Set.of(
            "caseNumber", "title", "classification", "status", "createdAt", "updatedAt", "closedAt");
    private static final Set<String> DOCUMENT_SORT_FIELDS = Set.of(
            "title", "docType", "classification", "approvalStatus", "createdAt", "updatedAt");

    private final CaseRepository caseRepository;
    private final CaseMemberRepository caseMemberRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;

    public CaseService(CaseRepository caseRepository,
                       CaseMemberRepository caseMemberRepository,
                       DocumentRepository documentRepository,
                       UserRepository userRepository,
                       AccessPolicy accessPolicy,
                       AuditService auditService) {
        this.caseRepository = caseRepository;
        this.caseMemberRepository = caseMemberRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CaseSummaryResponse> list(String q, CaseStatus status, Pageable pageable,
                                                  UserPrincipal principal) {
        User user = requireCurrentUser(principal);
        Specification<Case> spec = (root, query, cb) -> cb.conjunction();

        boolean globalReader = user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.AUDITOR;
        if (!globalReader) {
            spec = spec.and(accessibleTo(user.getId()));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (q != null && !q.isBlank()) {
            String pattern = likePattern(q);
            spec = spec.and((root, query, cb) -> {
                var description = root.<String>get("description");
                return cb.or(
                        cb.like(cb.lower(root.get("caseNumber")), pattern),
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(cb.coalesce(description, "")), pattern)
                );
            });
        }

        Pageable sanitized = PageableSupport.sanitize(
                pageable, CASE_SORT_FIELDS, Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<Case> page = caseRepository.findAll(spec, sanitized);
        return PageResponse.from(page.map(c ->
                CaseSummaryResponse.from(c, accessPolicy.getCaseAccessLevel(user, c))));
    }

    @Transactional(readOnly = true)
    public CaseDetailResponse get(UUID caseId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseAccess(user, caseEntity, ipAddress);
        return toDetail(caseEntity, user);
    }

    public CaseDetailResponse create(CreateCaseRequest request, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        if (!accessPolicy.canCreateCase(user)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), null, null,
                    "CASE", "Role cannot create cases", ipAddress);
            throw new AccessDeniedException("Access denied");
        }

        String caseNumber = request.caseNumber() == null ? "" : request.caseNumber().trim();
        if (caseNumber.isEmpty()) {
            throw new IllegalArgumentException("Case number must not be blank");
        }
        if (caseRepository.existsByCaseNumber(caseNumber)) {
            throw new ConflictException("Case number already exists");
        }
        String title = request.title() == null ? "" : request.title().trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("Title must not be blank");
        }
        User leadOfficer = userRepository.findById(request.leadOfficerId())
                .orElseThrow(() -> new EntityNotFoundException("Lead officer not found"));

        Case caseEntity = new Case();
        caseEntity.setCaseNumber(caseNumber);
        caseEntity.setTitle(title);
        caseEntity.setDescription(request.description());
        caseEntity.setClassification(request.classification());
        caseEntity.setStatus(CaseStatus.UNDER_INVESTIGATION);
        caseEntity.setLeadOfficer(leadOfficer);
        caseEntity.setCreatedBy(user);
        caseEntity = caseRepository.saveAndFlush(caseEntity);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("caseNumber", caseEntity.getCaseNumber());
        details.put("classification", caseEntity.getClassification().name());
        details.put("leadOfficerId", leadOfficer.getId().toString());
        auditService.log(AuditService.Action.CASE_CREATED,
                user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(), details, ipAddress);

        return toDetail(caseEntity, user);
    }

    public CaseDetailResponse update(UUID caseId, UpdateCaseRequest request,
                                     UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseEdit(user, caseEntity, ipAddress);

        Map<String, Object> changed = new LinkedHashMap<>();
        if (request.title() != null) {
            String title = request.title().trim();
            if (title.isEmpty()) {
                throw new IllegalArgumentException("Title must not be blank");
            }
            if (!title.equals(caseEntity.getTitle())) {
                caseEntity.setTitle(title);
                changed.put("title", title);
            }
        }
        if (request.description() != null && !request.description().equals(caseEntity.getDescription())) {
            caseEntity.setDescription(request.description());
            changed.put("description", "updated");
        }
        if (request.classification() != null && request.classification() != caseEntity.getClassification()) {
            caseEntity.setClassification(request.classification());
            changed.put("classification", request.classification().name());
        }
        if (request.status() != null && request.status() != caseEntity.getStatus()) {
            caseEntity.setStatus(request.status());
            changed.put("status", request.status().name());
            if (request.status() == CaseStatus.CLOSED) {
                caseEntity.setClosedAt(OffsetDateTime.now(ZoneOffset.UTC));
            } else {
                caseEntity.setClosedAt(null);
            }
        }
        if (request.leadOfficerId() != null
                && (caseEntity.getLeadOfficer() == null
                    || !request.leadOfficerId().equals(caseEntity.getLeadOfficer().getId()))) {
            User leadOfficer = userRepository.findById(request.leadOfficerId())
                    .orElseThrow(() -> new EntityNotFoundException("Lead officer not found"));
            caseEntity.setLeadOfficer(leadOfficer);
            changed.put("leadOfficerId", leadOfficer.getId().toString());
        }

        caseEntity = caseRepository.saveAndFlush(caseEntity);
        if (!changed.isEmpty()) {
            auditService.log(AuditService.Action.CASE_UPDATED,
                    user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(), changed, ipAddress);
        }
        return toDetail(caseEntity, user);
    }

    @Transactional(readOnly = true)
    public List<CaseMemberResponse> listMembers(UUID caseId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseAccess(user, caseEntity, ipAddress);
        return caseMemberRepository.findByCaseEntity(caseEntity).stream()
                .sorted(Comparator.comparing(CaseMember::getAddedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(CaseMemberResponse::from)
                .toList();
    }

    public CaseMemberResponse upsertMember(UUID caseId, UUID userId, AccessLevel access,
                                           UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseEdit(user, caseEntity, ipAddress);

        if (access == null) {
            throw new IllegalArgumentException("Access level is required");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (target.getStatus() == UserStatus.DISABLED) {
            throw new IllegalArgumentException("Cannot add a disabled user to a case");
        }
        if (caseEntity.getLeadOfficer() != null && caseEntity.getLeadOfficer().getId().equals(target.getId())) {
            throw new IllegalArgumentException("Lead officer access cannot be changed here");
        }

        Optional<CaseMember> existing = caseMemberRepository.findByCaseEntityAndUser(caseEntity, target);
        if (existing.isPresent()) {
            CaseMember member = existing.get();
            if (member.getAccess() != access) {
                member.setAccess(access);
                member = caseMemberRepository.save(member);
                Map<String, Object> details = new LinkedHashMap<>();
                details.put("userId", target.getId().toString());
                details.put("access", access.name());
                auditService.log(AuditService.Action.CASE_MEMBER_UPDATED,
                        user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(), details, ipAddress);
            }
            return CaseMemberResponse.from(member);
        }

        CaseMember member = new CaseMember();
        member.setId(new CaseMemberId(caseEntity, target));
        member.setAccess(access);
        member.setAddedBy(user);
        member = caseMemberRepository.save(member);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("userId", target.getId().toString());
        details.put("access", access.name());
        auditService.log(AuditService.Action.CASE_MEMBER_ADDED,
                user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(), details, ipAddress);
        return CaseMemberResponse.from(member);
    }

    public void removeMember(UUID caseId, UUID userId, UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseEdit(user, caseEntity, ipAddress);

        User target = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (caseEntity.getLeadOfficer() != null && caseEntity.getLeadOfficer().getId().equals(target.getId())) {
            throw new IllegalArgumentException("Lead officer cannot be removed; change the lead officer instead");
        }
        CaseMember member = caseMemberRepository.findByCaseEntityAndUser(caseEntity, target)
                .orElseThrow(() -> new EntityNotFoundException("Case member not found"));
        caseMemberRepository.delete(member);

        auditService.log(AuditService.Action.CASE_MEMBER_REMOVED,
                user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                Map.of("userId", target.getId().toString()), ipAddress);
    }

    @Transactional(readOnly = true)
    public PageResponse<DocumentSummaryResponse> listDocuments(UUID caseId, Pageable pageable,
                                                               UserPrincipal principal, String ipAddress) {
        User user = requireCurrentUser(principal);
        Case caseEntity = findCase(caseId);
        requireCaseAccess(user, caseEntity, ipAddress);

        Pageable sanitized = PageableSupport.sanitize(
                pageable, DOCUMENT_SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Document> page = accessPolicy.canAccessSecretDocuments(user, caseEntity)
                ? documentRepository.findByCaseEntity(caseEntity, sanitized)
                : documentRepository.findByCaseEntityAndClassificationNot(
                        caseEntity, ClassificationLevel.SECRET, sanitized);
        return PageResponse.from(page.map(DocumentSummaryResponse::from));
    }

    private Specification<Case> accessibleTo(UUID userId) {
        return (root, query, cb) -> {
            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<CaseMember> member = subquery.from(CaseMember.class);
            subquery.select(cb.literal(1));
            subquery.where(cb.and(
                    cb.equal(member.get("id").get("caseEntity").get("id"), root.get("id")),
                    cb.equal(member.get("id").get("userEntity").get("id"), userId)
            ));
            return cb.or(
                    cb.equal(root.get("leadOfficer").get("id"), userId),
                    cb.exists(subquery)
            );
        };
    }

    private CaseDetailResponse toDetail(Case caseEntity, User user) {
        long memberCount = caseMemberRepository.countByCaseEntity(caseEntity);
        long documentCount = documentRepository.countByCaseEntity(caseEntity);
        return CaseDetailResponse.from(caseEntity,
                accessPolicy.getCaseAccessLevel(user, caseEntity), memberCount, documentCount);
    }

    private Case findCase(UUID caseId) {
        return caseRepository.findById(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Case not found"));
    }

    private void requireCaseAccess(User user, Case caseEntity, String ipAddress) {
        if (!accessPolicy.canAccessCase(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "No access to case", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireCaseEdit(User user, Case caseEntity, String ipAddress) {
        if (!accessPolicy.canAccessCase(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "No access to case", ipAddress);
            throw new AccessDeniedException("Access denied");
        }
        if (!accessPolicy.canEditCaseMetadata(user, caseEntity)) {
            auditService.logAccessDenied(user.getId(), user.getEmail(), caseEntity.getId(), caseEntity.getId(),
                    "CASE", "Insufficient case access", ipAddress);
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

    private String likePattern(String q) {
        return "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
