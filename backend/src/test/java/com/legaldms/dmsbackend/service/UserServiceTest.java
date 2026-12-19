package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.PasswordResetToken;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.PasswordResetTokenRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private UserRepository userRepository;
    private PasswordResetTokenRepository tokenRepository;
    private PasswordEncoder passwordEncoder;
    private AuditService auditService;
    private AccountLockService accountLockService;
    private NotificationService notificationService;
    private EmailService emailService;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        tokenRepository = mock(PasswordResetTokenRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        auditService = mock(AuditService.class);
        accountLockService = mock(AccountLockService.class);
        notificationService = mock(NotificationService.class);
        emailService = mock(EmailService.class);
        userService = new UserService(
                userRepository,
                tokenRepository,
                passwordEncoder,
                auditService,
                accountLockService,
                notificationService,
                emailService,
                "http://localhost:5173/"
        );
    }

    @Test
    void resetPasswordActivatesInvitedUserMarksTokenUsedAndAudits() {
        User user = user(UserStatus.INVITED);
        PasswordResetToken token = resetToken(user, OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(tokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("newPassword!")).thenReturn("encoded-hash");

        userService.resetPassword("raw-reset-token", "newPassword!", "127.0.0.1");

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(tokenRepository).findByTokenHashForUpdate(hashCaptor.capture());
        assertThat(hashCaptor.getValue()).matches("[0-9a-f]{64}");
        assertThat(hashCaptor.getValue()).isNotEqualTo("raw-reset-token");
        assertThat(user.getPasswordHash()).isEqualTo("encoded-hash");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getFailedLoginCount()).isZero();
        assertThat(token.getUsedAt()).isNotNull();
        verify(userRepository).save(user);
        verify(tokenRepository).save(token);
        verify(accountLockService).clearLock(user.getId());
        verify(auditService).log(
                eq(AuditService.Action.PASSWORD_RESET_COMPLETED),
                eq(user.getId()),
                eq(user.getEmail()),
                eq(user.getId()),
                isNull(),
                anyMap(),
                eq("127.0.0.1")
        );
    }

    @Test
    void resetPasswordRejectsUsedExpiredAndDisabledTokens() {
        User activeUser = user(UserStatus.ACTIVE);
        PasswordResetToken used = resetToken(activeUser, OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        used.setUsedAt(OffsetDateTime.now(ZoneOffset.UTC));
        when(tokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(used));

        assertThatThrownBy(() -> userService.resetPassword("token", "newPassword!", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid or expired reset token");
        verify(userRepository, never()).save(any());

        PasswordResetToken expired = resetToken(activeUser, OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        when(tokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(expired));
        assertThatThrownBy(() -> userService.resetPassword("token", "newPassword!", null))
                .isInstanceOf(IllegalArgumentException.class);

        User disabledUser = user(UserStatus.DISABLED);
        PasswordResetToken forDisabled = resetToken(disabledUser, OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(tokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(forDisabled));
        assertThatThrownBy(() -> userService.resetPassword("token", "newPassword!", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void forgotPasswordDoesNothingForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("missing@example.test")).thenReturn(Optional.empty());

        userService.initiatePasswordReset("missing@example.test", "127.0.0.1");

        verifyNoInteractions(tokenRepository, auditService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void forgotPasswordStoresOnlySha256HashAndExpiresInThirtyMinutes() {
        User user = user(UserStatus.ACTIVE);
        when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(emailService.sendPasswordReset(eq(user), anyString()))
                .thenReturn(EmailService.DeliveryOutcome.LOGGED);

        userService.initiatePasswordReset(user.getEmail(), "127.0.0.1");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());
        PasswordResetToken saved = tokenCaptor.getValue();
        assertThat(saved.getTokenHash()).matches("[0-9a-f]{64}");
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getExpiresAt()).isAfter(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(29));
        assertThat(saved.getExpiresAt()).isBefore(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(31));
        verify(tokenRepository).deleteByUserAndUsedAtIsNull(user);
        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordReset(eq(user), linkCaptor.capture());
        assertThat(linkCaptor.getValue())
                .startsWith("http://localhost:5173/reset-password?token=")
                .doesNotContain(saved.getTokenHash());
        verify(auditService).log(
                eq(AuditService.Action.PASSWORD_RESET_REQUESTED),
                eq(user.getId()),
                eq(user.getEmail()),
                eq(user.getId()),
                isNull(),
                anyMap(),
                eq("127.0.0.1")
        );
        verify(notificationService).create(
                eq(user),
                eq(NotificationService.TYPE_PASSWORD_RESET_REQUESTED),
                anyString(),
                isNull()
        );
    }

    @Test
    void inviteSetPasswordLinkDoesNotCreatePasswordResetNotification() {
        User invited = user(UserStatus.INVITED);
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(emailService.sendInvite(eq(invited), anyString()))
                .thenReturn(EmailService.DeliveryOutcome.LOGGED);

        userService.issueSetPasswordLink(invited, "invite", "127.0.0.1");

        verify(tokenRepository).deleteByUserAndUsedAtIsNull(invited);
        verify(tokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).sendInvite(eq(invited), anyString());
        verify(emailService, never()).sendPasswordReset(any(), anyString());
        verify(notificationService, never()).create(any(), anyString(), anyString(), any());
    }

    @Test
    void createsActiveAdminOnlyWhenNoUsersExistAndCredentialsAreSet() {
        when(userRepository.count()).thenReturn(0L);
        when(passwordEncoder.encode("bootstrap-password")).thenReturn("encoded");

        userService.createAdminIfNotExists("admin@example.test", "bootstrap-password");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User admin = userCaptor.getValue();
        assertThat(admin.getEmail()).isEqualTo("admin@example.test");
        assertThat(admin.getPasswordHash()).isEqualTo("encoded");
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(admin.getFailedLoginCount()).isZero();
    }

    @Test
    void adminBootstrapIsInactiveWhenUsersExistOrCredentialsAreBlank() {
        when(userRepository.count()).thenReturn(1L);

        userService.createAdminIfNotExists("admin@example.test", "bootstrap-password");

        verify(userRepository, never()).save(any());

        UserRepository freshRepository = mock(UserRepository.class);
        PasswordResetTokenRepository freshTokens = mock(PasswordResetTokenRepository.class);
        PasswordEncoder freshEncoder = mock(PasswordEncoder.class);
        UserService freshService = new UserService(
                freshRepository, freshTokens, freshEncoder, mock(AuditService.class),
                mock(AccountLockService.class), mock(NotificationService.class),
                mock(EmailService.class), "http://localhost:5173");
        freshService.createAdminIfNotExists("", "");
        verifyNoInteractions(freshRepository, freshEncoder);
    }

    private User user(UserStatus status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(UserRole.PROSECUTOR);
        user.setStatus(status);
        user.setTwoFactorEnabled(false);
        user.setFailedLoginCount(0);
        return user;
    }

    private PasswordResetToken resetToken(User user, OffsetDateTime expiresAt) {
        PasswordResetToken token = new PasswordResetToken();
        token.setId(UUID.randomUUID());
        token.setUser(user);
        token.setTokenHash("hash");
        token.setExpiresAt(expiresAt);
        return token;
    }
}
