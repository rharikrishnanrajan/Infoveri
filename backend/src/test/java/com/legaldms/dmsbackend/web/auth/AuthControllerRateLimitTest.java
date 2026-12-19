package com.legaldms.dmsbackend.web.auth;

import com.legaldms.dmsbackend.security.JwtService;
import com.legaldms.dmsbackend.service.AccountLockService;
import com.legaldms.dmsbackend.service.AuditService;
import com.legaldms.dmsbackend.service.AuthRateLimitService;
import com.legaldms.dmsbackend.service.LegalAcceptanceService;
import com.legaldms.dmsbackend.service.RateLimitExceededException;
import com.legaldms.dmsbackend.service.UserService;
import com.legaldms.dmsbackend.web.dto.ForgotPasswordRequest;
import com.legaldms.dmsbackend.web.dto.LoginRequest;
import com.legaldms.dmsbackend.web.dto.ResetPasswordRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AuthControllerRateLimitTest {

    private UserService userService;
    private AuthRateLimitService rateLimitService;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        rateLimitService = mock(AuthRateLimitService.class);
        controller = new AuthController(
                mock(AuthenticationManager.class),
                mock(JwtService.class),
                userService,
                mock(AuditService.class),
                mock(LegalAcceptanceService.class),
                mock(AccountLockService.class),
                rateLimitService);
    }

    @Test
    void loginChecksRateLimitBeforeLookingUpUser() {
        MockHttpServletRequest request = requestFrom("203.0.113.20");
        doThrow(new RateLimitExceededException(30))
                .when(rateLimitService).checkLogin("203.0.113.20", "alice@example.test");

        assertThatThrownBy(() -> controller.login(
                new LoginRequest(" alice@example.test ", "secret"), request))
                .isInstanceOf(RateLimitExceededException.class);
        verifyNoInteractions(userService);
    }

    @Test
    void forgotPasswordChecksRateLimitBeforeIssuingLink() {
        MockHttpServletRequest request = requestFrom("203.0.113.21");
        doThrow(new RateLimitExceededException(60))
                .when(rateLimitService).checkForgotPassword("203.0.113.21", "alice@example.test");

        assertThatThrownBy(() -> controller.forgotPassword(
                new ForgotPasswordRequest("alice@example.test"), request))
                .isInstanceOf(RateLimitExceededException.class);
        verify(userService, never()).initiatePasswordReset(anyString(), any());
    }

    @Test
    void resetPasswordChecksRateLimitBeforeConsumingToken() {
        MockHttpServletRequest request = requestFrom("203.0.113.22");
        doThrow(new RateLimitExceededException(60))
                .when(rateLimitService).checkResetPassword("203.0.113.22", "reset-token");

        assertThatThrownBy(() -> controller.resetPassword(
                new ResetPasswordRequest("reset-token", "newPassword!"), request))
                .isInstanceOf(RateLimitExceededException.class);
        verify(userService, never()).resetPassword(anyString(), anyString(), anyString());
    }

    @Test
    void forgotPasswordWithinLimitProceeds() {
        MockHttpServletRequest request = requestFrom("203.0.113.23");

        controller.forgotPassword(new ForgotPasswordRequest("alice@example.test"), request);

        verify(rateLimitService).checkForgotPassword("203.0.113.23", "alice@example.test");
        verify(userService).initiatePasswordReset("alice@example.test", "203.0.113.23");
    }

    private static MockHttpServletRequest requestFrom(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.setRemoteAddr(ip);
        return request;
    }
}
