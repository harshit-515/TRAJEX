package com.trajex.backend.auth;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    // ==================================================
    // 1. Find and lock password reset token
    // ==================================================

    @Transactional(propagation = Propagation.MANDATORY)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t FROM PasswordResetToken t
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    // ==================================================
    // 2. Invalidate all unused tokens belonging to a user
    // ==================================================

    @Transactional(propagation = Propagation.MANDATORY)
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE PasswordResetToken t
            SET t.usedAt = :usedAt
            WHERE t.user.id = :userId
            AND t.usedAt IS NULL
            """)
    int invalidateAllTokensByUserId(
            @Param("userId") Long userId,
            @Param("usedAt") Instant usedAt
    );

    // ==================================================
    // 3. Delete expired password reset tokens
    // ==================================================

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("""
            DELETE FROM PasswordResetToken t
            WHERE t.expiresAt <= :now
            """)
    int deleteExpiredTokens(
            @Param("now") Instant now
    );
}