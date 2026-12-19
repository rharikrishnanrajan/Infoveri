package com.legaldms.dmsbackend.web.legal;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.LegalAcceptanceService;
import com.legaldms.dmsbackend.web.dto.ErrorResponse;
import com.legaldms.dmsbackend.web.dto.LegalAcceptRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@RestController
@RequestMapping("/api/legal")
public class LegalController {

    private final LegalAcceptanceService legalAcceptanceService;

    public LegalController(LegalAcceptanceService legalAcceptanceService) {
        this.legalAcceptanceService = legalAcceptanceService;
    }

    @GetMapping("/status")
    public ResponseEntity<?> status(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return ResponseEntity.status(401).body(new ErrorResponse(
                    OffsetDateTime.now(ZoneOffset.UTC), 401, "Unauthorized", "Not authenticated", "/api/legal/status"
            ));
        }
        LegalAcceptanceService.StatusResponse status = legalAcceptanceService.getStatus(principal.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/accept")
    public ResponseEntity<?> accept(@Valid @RequestBody LegalAcceptRequest request,
                                    Authentication authentication,
                                    HttpServletRequest httpRequest) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return ResponseEntity.status(401).body(new ErrorResponse(
                    OffsetDateTime.now(ZoneOffset.UTC), 401, "Unauthorized", "Not authenticated", "/api/legal/accept"
            ));
        }

        legalAcceptanceService.accept(
                principal.getId(),
                request.termsVersion(),
                request.privacyVersion(),
                principal.getEmail(),
                ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.noContent().build();
    }
}
