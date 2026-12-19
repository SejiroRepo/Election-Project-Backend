package com.ellectronic.voting.security.repository;

import com.ellectronic.voting.security.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

  Optional<PasswordResetToken> findByTokenHash(String tokenHash);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT t FROM PasswordResetToken t WHERE t.tokenHash = :tokenHash")
  Optional<PasswordResetToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

  @Modifying(flushAutomatically = true)
  @Query("""
    UPDATE PasswordResetToken t
    SET t.invalidatedAt = :now
    WHERE t.user.id = :userId
      AND t.usedAt IS NULL
      AND t.invalidatedAt IS NULL
    """)
  int invalidateActiveTokensForUser(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

  long countByUserIdAndCreatedAtAfter(UUID userId, LocalDateTime cutoff);

  List<PasswordResetToken> findAllByUserId(UUID userId);
}
