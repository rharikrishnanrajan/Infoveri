package com.legaldms.dmsbackend.security;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.service.LegalAcceptanceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LegalGateFilterTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsAuthenticatedUserWhoHasNotAcceptedCurrentLegalVersions() throws Exception {
        LegalAcceptanceService legalAcceptanceService = mock(LegalAcceptanceService.class);
        LegalGateFilter filter = new LegalGateFilter(legalAcceptanceService);
        UserPrincipal principal = principal(UserStatus.ACTIVE);
        authenticate(principal);
        when(legalAcceptanceService.hasAcceptedCurrentVersions(principal.getId())).thenReturn(false);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("LEGAL_ACCEPTANCE_REQUIRED");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void allowsAuthenticatedUserWhoAcceptedAndContinuesChain() throws Exception {
        LegalAcceptanceService legalAcceptanceService = mock(LegalAcceptanceService.class);
        LegalGateFilter filter = new LegalGateFilter(legalAcceptanceService);
        UserPrincipal principal = principal(UserStatus.ACTIVE);
        authenticate(principal);
        when(legalAcceptanceService.hasAcceptedCurrentVersions(principal.getId())).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void exemptsAuthLegalAndHealthPaths() throws Exception {
        LegalAcceptanceService legalAcceptanceService = mock(LegalAcceptanceService.class);
        LegalGateFilter filter = new LegalGateFilter(legalAcceptanceService);
        UserPrincipal principal = principal(UserStatus.ACTIVE);
        authenticate(principal);

        for (String path : new String[]{"/api/auth/me", "/api/legal/status", "/actuator/health/readiness"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, response, chain);

            assertThat(chain.getRequest()).as(path).isSameAs(request);
        }
        verify(legalAcceptanceService, never()).hasAcceptedCurrentVersions(principal.getId());
    }

    @Test
    void letsUnauthenticatedRequestsContinueToSecurityChain() throws Exception {
        LegalAcceptanceService legalAcceptanceService = mock(LegalAcceptanceService.class);
        LegalGateFilter filter = new LegalGateFilter(legalAcceptanceService);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/cases");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        verify(legalAcceptanceService, never()).hasAcceptedCurrentVersions(org.mockito.ArgumentMatchers.any());
    }

    private UserPrincipal principal(UserStatus status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(UserRole.INVESTIGATING_OFFICER);
        user.setStatus(status);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return new UserPrincipal(user);
    }

    private void authenticate(UserPrincipal principal) {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
