package com.legaldms.dmsbackend.web.dto;

import java.util.List;

/** Caller-scoped dashboard summary. */
public record DashboardResponse(
        long activeCases,
        long documents,
        long pendingApprovals,
        String integrityStatus,
        List<DocumentSummaryResponse> recentDocuments,
        List<DashboardActivityResponse> recentActivity
) {
}
