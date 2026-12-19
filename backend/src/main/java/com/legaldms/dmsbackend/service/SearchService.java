package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.repository.SearchQueryRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.SearchResultResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Ranked, access-filtered full-text search across documents. */
@Service
public class SearchService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final SearchQueryRepository searchQueryRepository;
    private final AccessPolicy accessPolicy;

    public SearchService(UserRepository userRepository,
                         SearchQueryRepository searchQueryRepository,
                         AccessPolicy accessPolicy) {
        this.userRepository = userRepository;
        this.searchQueryRepository = searchQueryRepository;
        this.accessPolicy = accessPolicy;
    }

    @Transactional(readOnly = true)
    public PageResponse<SearchResultResponse> search(String q,
                                                     UUID caseId,
                                                     DocumentType type,
                                                     ClassificationLevel classification,
                                                     OffsetDateTime from,
                                                     OffsetDateTime to,
                                                     Pageable pageable,
                                                     UserPrincipal principal) {
        User user = requireCurrentUser(principal);
        String queryText = q == null ? "" : q.trim();
        if (queryText.isEmpty()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }

        int page = pageNumber(pageable);
        int size = pageSize(pageable);
        long offset = (long) page * size;

        UUID scopeUserId = accessPolicy.hasGlobalReadAccess(user) ? null : user.getId();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        SearchQueryRepository.SearchQuery query = new SearchQueryRepository.SearchQuery(
                queryText, caseId, type, classification, from, to,
                scopeUserId, scopeUserId != null ? now : null);

        SearchQueryRepository.SearchPage result = searchQueryRepository.search(query, size, offset);
        List<SearchResultResponse> content = result.hits().stream()
                .map(hit -> new SearchResultResponse(
                        hit.id(),
                        hit.title(),
                        hit.docType(),
                        hit.classification(),
                        hit.tags(),
                        hit.caseId(),
                        hit.caseNumber(),
                        hit.snippet(),
                        hit.rank(),
                        hit.createdAt()
                ))
                .toList();

        long total = result.totalElements();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
        return PageResponse.of(content, page, size, total, totalPages);
    }

    private User requireCurrentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new InsufficientAuthenticationException("Not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }

    private int pageNumber(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return 0;
        }
        return Math.max(pageable.getPageNumber(), 0);
    }

    private int pageSize(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
    }
}
