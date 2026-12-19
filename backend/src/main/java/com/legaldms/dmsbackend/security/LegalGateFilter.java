package com.legaldms.dmsbackend.security;

import com.legaldms.dmsbackend.service.LegalAcceptanceService;
import com.legaldms.dmsbackend.web.SecurityErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class LegalGateFilter extends OncePerRequestFilter {

    private static final List<String> EXEMPT_PREFIXES = List.of(
            "/api/auth/",
            "/api/legal/",
            "/actuator/health"
    );

    private final LegalAcceptanceService legalAcceptanceService;

    public LegalGateFilter(LegalAcceptanceService legalAcceptanceService) {
        this.legalAcceptanceService = legalAcceptanceService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        if (EXEMPT_PREFIXES.stream().anyMatch(path::startsWith)) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!legalAcceptanceService.hasAcceptedCurrentVersions(principal.getId())) {
            SecurityErrorWriter.write(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Forbidden",
                    "Legal acceptance required",
                    path,
                    "LEGAL_ACCEPTANCE_REQUIRED"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
