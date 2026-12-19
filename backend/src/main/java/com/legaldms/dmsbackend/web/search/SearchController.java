package com.legaldms.dmsbackend.web.search;

import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.service.SearchService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.SearchResultResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public PageResponse<SearchResultResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID caseId,
            @RequestParam(required = false) DocumentType type,
            @RequestParam(required = false) ClassificationLevel classification,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            Pageable pageable,
            Authentication authentication) {
        return searchService.search(q, caseId, type, classification, from, to, pageable,
                CurrentUser.require(authentication));
    }
}
