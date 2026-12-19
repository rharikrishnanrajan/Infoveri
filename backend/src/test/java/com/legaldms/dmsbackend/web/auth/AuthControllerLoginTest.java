package com.legaldms.dmsbackend.web.auth;

import com.legaldms.dmsbackend.domain.Department;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.security.JwtService;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.AccountLockService;
import com.legaldms.dmsbackend.service.AuditService;
import com.legaldms.dmsbackend.service.AuthRateLimitService;
import com.legaldms.dmsbackend.service.LegalAcceptanceService;
import com.legaldms.dmsbackend.service.UserService;
import com.legaldms.dmsbackend.web.dto.ErrorResponse;
import com.legaldms.dmsbackend.web.dto.LoginRequest;
import com.legaldms.dmsbackend.web.dto.LoginResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerLoginTest {

    private AuthenticationManager authenticationManager;
    private JwtService jwtService;
    private UserService userService;
    private AuditService auditService;
    private LegalAcceptanceService legalAcceptanceService;
    private AccountLockService accountLockService;
    private AuthRateLimitService rateLimitService;
    private AuthController controller;
    private User user;

    @BeforeEach
    void setUp() {
        authenticationManager = mock(AuthenticationManager.class);
        jwtService = mock(JwtService.class);
        userService = mock(UserService.class);
        auditService = mock(AuditService.class);
        legalAcceptanceService = mock(LegalAcceptanceService.class);
        accountLockService = mock(AccountLockService.class);
        rateLimitService = mock(AuthRateLimitService.class);
        controller = new AuthController(authenticationManager, jwtService, userService, auditService,
                legalAcceptanceService, accountLockService, rateLimitService);
        user = activeUser();
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void loginReturnsTokenUserAndLegalAcceptedOnValidCredentials() throws Exception {
        when(userService.findByEmailOrBadgeId("alice@example.test")).thenReturn(Optional.of(user));
        when(accountLockService.checkLock(user.getId())).thenReturn(AccountLockService.LockStatus.unlocked());
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                new UserPrincipal(user), null, new UserPrincipal(user).getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtService.generateAccessToken(user.getId(), "PROSECUTOR")).thenReturn("jwt-token");
        when(jwtService.parseToken("jwt-token")).thenReturn(new JwtService.JwtClaims(
                user.getId(), "PROSECUTOR", "access", Date.from(Instant.parse("2026-01-01T13:00:00Z"))));
        when(legalAcceptanceService.hasAcceptedCurrentVersions(user.getId())).thenReturn(true);

        MockHttpServletRequest request = requestFrom("203.0.113.50");
        ResponseEntity<?> response = controller.login(
                new LoginRequest(" alice@example.test ", "correct-password"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        LoginResponse body = (LoginResponse) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.token()).isEqualTo("jwt-token");
        assertThat(body.expiresAt()).isEqualTo(java.time.OffsetDateTime.parse("2026-01-01T13:00:00Z"));
        assertThat(body.legalAccepted()).isTrue();
        assertThat(body.user().id()).isEqualTo(user.getId());
        assertThat(body.user().email()).isEqualTo("alice@example.test");
        assertThat(body.user().role()).isEqualTo(UserRole.PROSECUTOR);
        assertThat(body.user().department()).isEqualTo("Investigation");

        verify(rateLimitService).checkLogin("203.0.113.50", "alice@example.test");
        verify(userService).recordSuccessfulLogin(user);
        verify(auditService).log(eq(AuditService.Action.LOGIN_SUCCESS), eq(user.getId()),
                eq(user.getEmail()), eq(user.getId()), isNull(), eq(Map.of("method", "password")),
                eq("203.0.113.50"));
    }

    @Test
    void loginUnknownIdentifierReturns401AndAuditsFailure() {
        when(userService.findByEmailOrBadgeId("ghost@example.test")).thenReturn(Optional.empty());
        MDC.put("X-Request-Id", "req-login-401");

        ResponseEntity<?> response = controller.login(
                new LoginRequest("ghost@example.test", "whatever"), requestFrom("203.0.113.51"));

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        ErrorResponse body = (ErrorResponse) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.message()).isEqualTo("Invalid credentials");
        assertThat(body.requestId()).isEqualTo("req-login-401");
        verify(auditService).logAuthFailure(isNull(), eq("ghost@example.test"), any(), eq("User not found"));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void loginDisabledAndInvitedUsersReturn403WithCodes() {
        user.setStatus(UserStatus.DISABLED);
        when(userService.findByEmailOrBadgeId("alice@example.test")).thenReturn(Optional.of(user));

        ResponseEntity<?> disabled = controller.login(
                new LoginRequest("alice@example.test", "pw"), requestFrom("203.0.113.52"));
        assertThat(disabled.getStatusCode().value()).isEqualTo(403);
        assertThat(((ErrorResponse) disabled.getBody()).code()).isEqualTo("ACCOUNT_DISABLED");

        user.setStatus(UserStatus.INVITED);
        ResponseEntity<?> invited = controller.login(
                new LoginRequest("alice@example.test", "pw"), requestFrom("203.0.113.53"));
        assertThat(invited.getStatusCode().value()).isEqualTo(403);
        assertThat(((ErrorResponse) invited.getBody()).code()).isEqualTo("ACCOUNT_INVITED");
        verify(userService, never()).recordSuccessfulLogin(any());
    }

    @Test
    void loginLockedAccountReturns403AccountLocked() {
        when(userService.findByEmailOrBadgeId("alice@example.test")).thenReturn(Optional.of(user));
        when(accountLockService.checkLock(user.getId()))
                .thenReturn(new AccountLockService.LockStatus(true, Instant.now().plusSeconds(600)));

        ResponseEntity<?> response = controller.login(
                new LoginRequest("alice@example.test", "pw"), requestFrom("203.0.113.54"));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(((ErrorResponse) response.getBody()).code()).isEqualTo("ACCOUNT_LOCKED");
        verify(authenticationManager, never()).authenticate(any());
        verify(auditService).logAuthFailure(eq(user.getId()), eq(user.getEmail()),
                eq("alice@example.test"), any(), eq("Account locked"));
    }

    @Test
    void loginBadCredentialsRegistersFailureAndReturns401OrLocked() {
        when(userService.findByEmailOrBadgeId("alice@example.test")).thenReturn(Optional.of(user));
        when(accountLockService.checkLock(user.getId())).thenReturn(AccountLockService.LockStatus.unlocked());
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad credentials"));
        when(accountLockService.registerFailedAttempt(user.getId()))
                .thenReturn(AccountLockService.LockStatus.unlocked());

        ResponseEntity<?> first = controller.login(
                new LoginRequest("alice@example.test", "wrong"), requestFrom("203.0.113.55"));
        assertThat(first.getStatusCode().value()).isEqualTo(401);
        assertThat(((ErrorResponse) first.getBody()).message()).isEqualTo("Invalid credentials");

        when(accountLockService.registerFailedAttempt(user.getId()))
                .thenReturn(new AccountLockService.LockStatus(true, Instant.now().plusSeconds(900)));
        ResponseEntity<?> locked = controller.login(
                new LoginRequest("alice@example.test", "wrong"), requestFrom("203.0.113.56"));
        assertThat(locked.getStatusCode().value()).isEqualTo(403);
        assertThat(((ErrorResponse) locked.getBody()).code()).isEqualTo("ACCOUNT_LOCKED");
        verify(userService, never()).recordSuccessfulLogin(any());
        verify(auditService, org.mockito.Mockito.atLeastOnce()).logAuthFailure(
                eq(user.getId()), eq(user.getEmail()), eq("alice@example.test"), any(), anyString());
    }

    private static MockHttpServletRequest requestFrom(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.setRemoteAddr(ip);
        return request;
    }

    private static User activeUser() {
        Department department = new Department();
        department.setId(UUID.randomUUID());
        department.setName("Investigation");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("alice@example.test");
        user.setFullName("Alice Prosecutor");
        user.setRole(UserRole.PROSECUTOR);
        user.setStatus(UserStatus.ACTIVE);
        user.setDepartment(department);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }
}
