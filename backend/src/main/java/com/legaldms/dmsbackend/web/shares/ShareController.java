package com.legaldms.dmsbackend.web.shares;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.service.ShareService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.CreateShareRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import com.legaldms.dmsbackend.web.dto.ShareResponse;
import com.legaldms.dmsbackend.web.dto.SharedWithMeResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ShareController {

    private final ShareService shareService;

    public ShareController(ShareService shareService) {
        this.shareService = shareService;
    }

    @PostMapping("/documents/{id}/shares")
    public ResponseEntity<ShareResponse> create(@PathVariable UUID id,
                                                @Valid @RequestBody CreateShareRequest request,
                                                Authentication authentication,
                                                HttpServletRequest httpRequest) {
        ShareResponse created = shareService.createShare(id, request, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/documents/" + id + "/shares/" + created.id()))
                .body(created);
    }

    @GetMapping("/documents/{id}/shares")
    public List<ShareResponse> list(@PathVariable UUID id,
                                    Authentication authentication,
                                    HttpServletRequest httpRequest) {
        return shareService.listShares(id, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
    }

    @DeleteMapping("/documents/{id}/shares/{shareId}")
    public ResponseEntity<Void> revoke(@PathVariable UUID id,
                                       @PathVariable UUID shareId,
                                       Authentication authentication,
                                       HttpServletRequest httpRequest) {
        shareService.revokeShare(id, shareId, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/shares/with-me")
    public PageResponse<SharedWithMeResponse> sharedWithMe(Pageable pageable,
                                                           Authentication authentication) {
        return shareService.listSharedWithMe(CurrentUser.require(authentication), pageable);
    }
}
