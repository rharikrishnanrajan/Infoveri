package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Approval;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.repository.AccessScope;
import com.legaldms.dmsbackend.repository.ApprovalRepository;
import com.legaldms.dmsbackend.repository.DashboardQueryRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.DashboardActivityResponse;
import com.legaldms.dmsbackend.web.dto.DashboardResponse;
import com.legaldms.dmsbackend.web.dto.DocumentSummaryResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Caller-scoped dashboard aggregation. */
@Service
public class DashboardService {

    private static final int RECENT_DOCUMENTS_LIMIT = 5;
    private static final int RECENT_ACTIVITY_LIMIT = 10;

    private final UserRepository userRepository;
    private final AccessPolicy accessPolicy;
    private final ApprovalRepository approvalRepository;
    private final DashboardQueryRepository dashboardQueryRepository;

    public DashboardService(UserRepository userRepository,
                            AccessPolicy accessPolicy,
                            ApprovalRepository approvalRepository,
                            DashboardQueryRepository dashboardQueryRepository) {
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.approvalRepository = approvalRepository;
        this.dashboardQueryRepository = dashboardQueryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(UserPrincipal principal) {
        User user = requireCurrentUser(principal);
        AccessScope scope = accessPolicy.hasGlobalReadAccess(user)
                ? AccessScope.global()
                : AccessScope.forUser(user.getId(), OffsetDateTime.now(ZoneOffset.UTC));

        long activeCases = dashboardQueryRepository.countActiveCases(scope);
        long documents = dashboardQueryRepository.countDocuments(scope);
        long pendingApprovals = countPendingApprovals(user);
        String integrityStatus = dashboardQueryRepository.integrityStatus(scope);
        List<DocumentSummaryResponse> recentDocuments =
                dashboardQueryRepository.recentDocuments(scope, RECENT_DOCUMENTS_LIMIT);
        List<DashboardActivityResponse> recentActivity =
                dashboardQueryRepository.recentActivity(scope, RECENT_ACTIVITY_LIMIT);

        return new DashboardResponse(activeCases, documents, pendingApprovals, integrityStatus,
                recentDocuments, recentActivity);
    }

    private long countPendingApprovals(User user) {
        if (!accessPolicy.canApprove(user)) {
            return 0L;
        }
        return approvalRepository.findPendingForApprover(user, ApprovalStatus.PENDING).stream()
                .map(Approval::getDocument)
                .filter(document -> document != null && accessPolicy.canAccessDocument(user, document))
                .count();
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }
}
