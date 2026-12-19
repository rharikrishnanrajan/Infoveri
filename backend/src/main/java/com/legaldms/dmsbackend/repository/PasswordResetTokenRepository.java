package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.PasswordResetToken;
import com.legaldms.dmsbackend.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    Optional<PasswordResetToken> findFirstByUserAndUsedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(User user, OffsetDateTime now);

    void deleteByUserAndUsedAtIsNotNull(User user);

    void deleteByExpiresAtBefore(OffsetDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM PasswordResetToken prt WHERE prt.user = :user AND prt.usedAt IS NULL")
    void deleteByUserAndUsedAtIsNull(@Param("user") User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT prt FROM PasswordResetToken prt WHERE prt.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}