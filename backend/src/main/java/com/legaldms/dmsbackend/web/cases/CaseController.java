package com.legaldms.dmsbackend.web.cases;

import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.CaseService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.CaseDetailResponse;
import com.legaldms.dmsbackend.web.dto.CaseMemberResponse;
import com.legaldms.dmsbackend.web.dto.CaseSummaryResponse;
import com.legaldms.dmsbackend.web.dto.CreateCaseRequest;
import com.legaldms.dmsbackend.web.dto.DocumentSummaryResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.UpdateCaseMemberRequest;
import com.legaldms.dmsbackend.web.dto.UpdateCaseRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping
    public PageResponse<CaseSummaryResponse> list(@RequestParam(required = false) String q,
                                                  @RequestParam(required = false) CaseStatus status,
                                                  Pageable pageable,
                                                  Authentication authentication) {
        return caseService.list(q, status, pageable, CurrentUser.require(authentication));
    }

    @PostMapping
    public ResponseEntity<CaseDetailResponse> create(@Valid @RequestBody CreateCaseRequest request,
                                                     Authentication authentication,
                                                     HttpServletRequest httpRequest) {
        CaseDetailResponse created = caseService.create(
                request, CurrentUser.require(authentication), ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/cases/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public CaseDetailResponse get(@PathVariable UUID id,
                                  Authentication authentication,
                                  HttpServletRequest httpRequest) {
        return caseService.get(id, CurrentUser.require(authentication), ClientIpResolver.resolve(httpRequest));
    }

    @PatchMapping("/{id}")
    public CaseDetailResponse update(@PathVariable UUID id,
                                     @Valid @RequestBody UpdateCaseRequest request,
                                     Authentication authentication,
                                     HttpServletRequest httpRequest) {
        return caseService.update(id, request, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @GetMapping("/{id}/members")
    public List<CaseMemberResponse> listMembers(@PathVariable UUID id,
                                                Authentication authentication,
                                                HttpServletRequest httpRequest) {
        return caseService.listMembers(id, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @PutMapping("/{id}/members/{userId}")
    public CaseMemberResponse upsertMember(@PathVariable UUID id,
                                           @PathVariable UUID userId,
                                           @Valid @RequestBody UpdateCaseMemberRequest request,
                                           Authentication authentication,
                                           HttpServletRequest httpRequest) {
        return caseService.upsertMember(id, userId, request.access(), CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(@PathVariable UUID id,
                                             @PathVariable UUID userId,
                                             Authentication authentication,
                                             HttpServletRequest httpRequest) {
        caseService.removeMember(id, userId, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/documents")
    public PageResponse<DocumentSummaryResponse> listDocuments(@PathVariable UUID id,
                                                               Pageable pageable,
                                                               Authentication authentication,
                                                               HttpServletRequest httpRequest) {
        return caseService.listDocuments(id, pageable, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }
}
