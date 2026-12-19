package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountLockServiceTest {

    private UserRepository userRepository;
    private AccountLockService accountLockService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        accountLockService = new AccountLockService(userRepository);
    }

    @Test
    void locksAccountAfterFiveFailedAttempts() {
        User user = user(0);
        when(userRepository.findByIdForUpdate(user.getId())).thenReturn(Optional.of(user));

        for (int attempt = 1; attempt <= 4; attempt++) {
            AccountLockService.LockStatus status = accountLockService.registerFailedAttempt(user.getId());
            assertThat(status.locked()).isFalse();
            assertThat(user.getFailedLoginCount()).isEqualTo(attempt);
            assertThat(accountLockService.checkLock(user.getId()).locked()).isFalse();
        }

        AccountLockService.LockStatus fifth = accountLockService.registerFailedAttempt(user.getId());
        assertThat(fifth.locked()).isTrue();
        assertThat(fifth.lockedUntil()).isNotNull();
        assertThat(user.getFailedLoginCount()).isEqualTo(5);

        AccountLockService.LockStatus current = accountLockService.checkLock(user.getId());
        assertThat(current.locked()).isTrue();
        assertThat(current.lockedUntil()).isEqualTo(fifth.lockedUntil());
    }

    @Test
    void persistedFailedCountStartsLockWindowAfterRestart() {
        User user = user(5);
        when(userRepository.findByIdForUpdate(user.getId())).thenReturn(Optional.of(user));

        AccountLockService.LockStatus status = accountLockService.checkLock(user.getId());

        assertThat(status.locked()).isTrue();
        assertThat(status.lockedUntil()).isNotNull();
    }

    @Test
    void clearLockRemovesInMemoryLockOnceFailuresHaveBeenReset() {
        User user = user(5);
        when(userRepository.findByIdForUpdate(user.getId())).thenReturn(Optional.of(user));
        assertThat(accountLockService.checkLock(user.getId()).locked()).isTrue();

        user.setFailedLoginCount(0);
        accountLockService.clearLock(user.getId());

        assertThat(accountLockService.checkLock(user.getId()).locked()).isFalse();
    }

    private User user(int failedAttempts) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFailedLoginCount(failedAttempts);
        return user;
    }
}
