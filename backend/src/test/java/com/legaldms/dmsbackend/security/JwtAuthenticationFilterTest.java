package com.legaldms.dmsbackend.security;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesActiveUserFromAccessToken() throws Exception {
        JwtService jwtService = jwtService();
        CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        User user = user(UserStatus.ACTIVE);
        UserPrincipal principal = new UserPrincipal(user);
        when(userDetailsService.loadUserById(user.getId())).thenReturn(principal);

        String token = jwtService.generateAccessToken(user.getId(), user.getRole().name());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isSameAs(principal);
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void authenticatesAsyncDispatchForStreamingResponses() throws Exception {
        JwtService jwtService = jwtService();
        CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        User user = user(UserStatus.ACTIVE);
        UserPrincipal principal = new UserPrincipal(user);
        when(userDetailsService.loadUserById(user.getId())).thenReturn(principal);

        String token = jwtService.generateAccessToken(user.getId(), user.getRole().name());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/documents/id/versions/v/download");
        request.setDispatcherType(jakarta.servlet.DispatcherType.ASYNC);
        request.addHeader("Authorization", "Bearer " + token);

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isSameAs(principal);
    }

    @Test
    void doesNotAuthenticateDisabledOrInvitedUser() throws Exception {
        for (UserStatus status : new UserStatus[]{UserStatus.DISABLED, UserStatus.INVITED}) {
            SecurityContextHolder.clearContext();
            JwtService jwtService = jwtService();
            CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
            JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

            User user = user(status);
            UserPrincipal principal = new UserPrincipal(user);
            when(userDetailsService.loadUserById(user.getId())).thenReturn(principal);

            String token = jwtService.generateAccessToken(user.getId(), user.getRole().name());
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            request.addHeader("Authorization", "Bearer " + token);
            MockFilterChain chain = new MockFilterChain();

            filter.doFilter(request, new MockHttpServletResponse(), chain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(chain.getRequest()).isSameAs(request);
        }
    }

    @Test
    void ignoresRefreshTokenAndInvalidAuthorizationHeader() throws Exception {
        JwtService jwtService = jwtService();
        CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        MockHttpServletRequest refreshRequest = new MockHttpServletRequest("GET", "/api/auth/me");
        refreshRequest.addHeader("Authorization", "Bearer " + jwtService.generateRefreshToken(UUID.randomUUID()));
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(refreshRequest, new MockHttpServletResponse(), chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        MockHttpServletRequest invalidRequest = new MockHttpServletRequest("GET", "/api/auth/me");
        invalidRequest.addHeader("Authorization", "Bearer not-a-jwt");
        MockFilterChain secondChain = new MockFilterChain();
        filter.doFilter(invalidRequest, new MockHttpServletResponse(), secondChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isSameAs(refreshRequest);
        assertThat(secondChain.getRequest()).isSameAs(invalidRequest);
    }

    private JwtService jwtService() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setAccessTokenTtlMinutes(60);
        properties.setRefreshTokenTtlDays(30);
        return new JwtService(properties);
    }

    private User user(UserStatus status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(UserRole.INVESTIGATING_OFFICER);
        user.setStatus(status);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }
}
