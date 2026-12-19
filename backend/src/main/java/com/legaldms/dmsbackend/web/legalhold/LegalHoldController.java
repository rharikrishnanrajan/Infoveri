package com.legaldms.dmsbackend.web.legalhold;

import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.service.LegalHoldService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.LegalHoldRequest;
import com.legaldms.dmsbackend.web.dto.LegalHoldResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
public class LegalHoldController {

    private final LegalHoldService legalHoldService;

    public LegalHoldController(LegalHoldService legalHoldService) {
        this.legalHoldService = legalHoldService;
    }

    @PostMapping("/documents/{id}/legal-hold")
    public ResponseEntity<LegalHoldResponse> place(@PathVariable UUID id,
                                                   @Valid @RequestBody LegalHoldRequest request,
                                                   Authentication authentication,
                                                   HttpServletRequest httpRequest) {
        LegalHoldResponse created = legalHoldService.place(id, request, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.created(URI.create("/api/legal-holds/" + created.id())).body(created);
    }

    @DeleteMapping("/documents/{id}/legal-hold")
    public ResponseEntity<Void> release(@PathVariable UUID id,
                                        Authentication authentication,
                                        HttpServletRequest httpRequest) {
        legalHoldService.release(id, CurrentUser.require(authentication),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/legal-holds")
    public List<LegalHoldResponse> listActive(Authentication authentication) {
        return legalHoldService.listActive(CurrentUser.require(authentication));
    }
}
