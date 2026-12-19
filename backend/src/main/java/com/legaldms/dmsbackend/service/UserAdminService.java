package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Department;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.DepartmentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.web.dto.InviteUserRequest;
import com.legaldms.dmsbackend.web.dto.UpdateUserRequest;
import com.legaldms.dmsbackend.web.dto.UserLookupResponse;
import com.legaldms.dmsbackend.web.dto.UserResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class UserAdminService {

    private static final Set<String> USER_SORT_FIELDS = Set.of(
            "fullName", "email", "badgeId", "role", "status", "createdAt", "lastLoginAt");
    private static final int LOOKUP_LIMIT = 50;

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final UserService userService;
    private final AccountLockService accountLockService;

    public UserAdminService(UserRepository userRepository,
                            DepartmentRepository departmentRepository,
                            UserService userService,
                            AccountLockService accountLockService) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.userService = userService;
        this.accountLockService = accountLockService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String q, UserRole role, UserStatus status, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> cb.conjunction();
        if (q != null && !q.isBlank()) {
            String pattern = likePattern(q);
            spec = spec.and((root, query, cb) -> {
                var badge = root.<String>get("badgeId");
                return cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(badge, "")), pattern)
                );
            });
        }
        if (role != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("role"), role));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }

        Pageable sanitized = PageableSupport.sanitize(
                pageable, USER_SORT_FIELDS, Sort.by(Sort.Direction.ASC, "fullName"));
        Page<User> page = userRepository.findAll(spec, sanitized);
        return PageResponse.from(page.map(UserResponse::from));
    }

    @Transactional(readOnly = true)
    public List<UserLookupResponse> lookup(String q, UserRole role) {
        String pattern = q == null || q.isBlank() ? null : likePattern(q);
        Specification<User> spec = (root, query, cb) -> {
            Predicate predicate = cb.equal(root.get("status"), UserStatus.ACTIVE);
            if (pattern != null) {
                var badge = root.<String>get("badgeId");
                predicate = cb.and(predicate, cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(badge, "")), pattern)
                ));
            }
            if (role != null) {
                predicate = cb.and(predicate, cb.equal(root.get("role"), role));
            }
            return predicate;
        };

        Pageable limit = PageRequest.of(0, LOOKUP_LIMIT, Sort.by(Sort.Direction.ASC, "fullName"));
        return userRepository.findAll(spec, limit).getContent().stream()
                .map(user -> new UserLookupResponse(user.getId(), user.getFullName(), user.getRole()))
                .toList();
    }

    public UserResponse invite(InviteUserRequest request, String ipAddress) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists");
        }
        String badgeId = request.badgeId() == null || request.badgeId().isBlank()
                ? null : request.badgeId().trim();
        if (badgeId != null && userRepository.existsByBadgeId(badgeId)) {
            throw new ConflictException("Badge ID already exists");
        }

        Department department = null;
        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Department not found"));
        }

        String fullName = request.fullName().trim();
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("Full name must not be blank");
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setRole(request.role());
        user.setDepartment(department);
        user.setBadgeId(badgeId);
        user.setStatus(UserStatus.INVITED);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        user = userRepository.save(user);

        userService.issueSetPasswordLink(user, "invite", ipAddress);
        return UserResponse.from(user);
    }

    public UserResponse update(UUID userId, UpdateUserRequest request) {
        User user = userRepository.findWithDepartmentById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.status() != null) {
            user.setStatus(request.status());
            if (request.status() == UserStatus.ACTIVE) {
                user.setFailedLoginCount(0);
                accountLockService.clearLock(user.getId());
            }
        }
        if (request.departmentId() != null) {
            Department department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Department not found"));
            user.setDepartment(department);
        }
        return UserResponse.from(userRepository.save(user));
    }

    private String likePattern(String q) {
        return "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
