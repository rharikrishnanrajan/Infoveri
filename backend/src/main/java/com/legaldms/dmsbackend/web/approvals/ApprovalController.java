package com.legaldms.dmsbackend.web.approvals;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.service.ApprovalService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.ApprovalResponse;
import com.legaldms.dmsbackend.web.dto.ApproveApprovalRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.RejectApprovalRequest;
import com.legaldms.dmsbackend.web.dto.RequestApprovalRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @PostMapping("/documents/{id}/approvals")
    public ResponseEntity<ApprovalResponse> request(@PathVariable UUID id,
                                                    @RequestBody(required = false) RequestApprovalRequest request,
                                                    Authentication authentication,
                                                    HttpServletRequest httpRequest) {
        ApprovalResponse created = approvalService.requestApproval(
                id, request, CurrentUser.require(authentication), ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/approvals/" + created.id())).body(created);
    }

    @GetMapping("/approvals/pending")
    public PageResponse<ApprovalResponse> pending(Pageable pageable,
                                                  Authentication authentication,
                                                  HttpServletRequest httpRequest) {
        return approvalService.listPending(pageable, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @PostMapping("/approvals/{id}/approve")
    public ApprovalResponse approve(@PathVariable UUID id,
                                    @Valid @RequestBody(required = false) ApproveApprovalRequest request,
                                    Authentication authentication,
                                    HttpServletRequest httpRequest) {
        return approvalService.approve(id, request != null ? request.comment() : null,
                CurrentUser.require(authentication), ClientIpResolver.resolve(httpRequest));
    }

    @PostMapping("/approvals/{id}/reject")
    public ApprovalResponse reject(@PathVariable UUID id,
                                   @Valid @RequestBody RejectApprovalRequest request,
                                   Authentication authentication,
                                   HttpServletRequest httpRequest) {
        return approvalService.reject(id, request.comment(), CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }
}
