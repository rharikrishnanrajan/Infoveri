package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts failed password attempts and enforces a 15 minute lockout after
 * five failures. The counter is persisted in users.failed_login_count; the
 * lock window is held in memory because the schema has no lock timestamp.
 */
@Service
public class AccountLockService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final ConcurrentHashMap<UUID, Instant> lockedUntil = new ConcurrentHashMap<>();

    public AccountLockService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public LockStatus checkLock(UUID userId) {
        if (userId == null) {
            return LockStatus.unlocked();
        }

        User user = userRepository.findByIdForUpdate(userId).orElse(null);
        if (user == null) {
            return LockStatus.unlocked();
        }

        Instant now = Instant.now();
        Instant until = lockedUntil.get(userId);
        if (until != null) {
            if (now.isBefore(until)) {
                return new LockStatus(true, until);
            }
            lockedUntil.remove(userId);
            if (user.getFailedLoginCount() != null && user.getFailedLoginCount() != 0) {
                user.setFailedLoginCount(0);
                userRepository.save(user);
            }
            return LockStatus.unlocked();
        }

        // A persisted count >= 5 without an in-memory window can happen after
        // a restart. Start a fresh lock window rather than leaving it locked forever.
        if (user.getFailedLoginCount() != null && user.getFailedLoginCount() >= MAX_FAILED_ATTEMPTS) {
            Instant newUntil = now.plus(LOCK_DURATION);
            lockedUntil.put(userId, newUntil);
            return new LockStatus(true, newUntil);
        }

        return LockStatus.unlocked();
    }

    @Transactional
    public LockStatus registerFailedAttempt(UUID userId) {
        if (userId == null) {
            return LockStatus.unlocked();
        }

        User user = userRepository.findByIdForUpdate(userId).orElse(null);
        if (user == null) {
            return LockStatus.unlocked();
        }

        int current = user.getFailedLoginCount() == null ? 0 : user.getFailedLoginCount();
        int next = Math.min(current + 1, MAX_FAILED_ATTEMPTS);
        user.setFailedLoginCount(next);
        userRepository.save(user);

        if (next >= MAX_FAILED_ATTEMPTS) {
            Instant until = Instant.now().plus(LOCK_DURATION);
            lockedUntil.put(userId, until);
            return new LockStatus(true, until);
        }
        return LockStatus.unlocked();
    }

    public void clearLock(UUID userId) {
        if (userId != null) {
            lockedUntil.remove(userId);
        }
    }

    public record LockStatus(boolean locked, Instant lockedUntil) {
        public static LockStatus unlocked() {
            return new LockStatus(false, null);
        }
    }
}
