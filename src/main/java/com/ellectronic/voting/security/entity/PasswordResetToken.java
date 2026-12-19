package com.ellectronic.voting.security.entity;

import com.ellectronic.voting.auth.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "password_reset_tokens",
  uniqueConstraints = {
    @UniqueConstraint(name = "uk_password_reset_token_hash", columnNames = "token_hash")
  },
  indexes = {
    @Index(name = "idx_password_reset_token_user", columnList = "user_id"),
    @Index(name = "idx_password_reset_token_expires_at", columnList = "expires_at")
  }
)
public class PasswordResetToken {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "token_hash", nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;

  @Column(name = "used_at")
  private LocalDateTime usedAt;

  @Column(name = "invalidated_at")
  private LocalDateTime invalidatedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Version
  @Column(nullable = false)
  private Long version;

  protected PasswordResetToken() {
  }

  public PasswordResetToken(
    User user,
    String tokenHash,
    LocalDateTime expiresAt,
    LocalDateTime createdAt
  ) {
    this.user = user;
    this.tokenHash = tokenHash;
    this.expiresAt = expiresAt;
    this.createdAt = createdAt;
  }

  @PrePersist
  protected void onCreate() {
    if (this.createdAt == null) {
      this.createdAt = LocalDateTime.now();
    }
  }

  public boolean isUsed() {
    return usedAt != null;
  }

  public boolean isInvalidated() {
    return invalidatedAt != null;
  }

  public boolean isExpired(LocalDateTime now) {
    return !expiresAt.isAfter(now);
  }

  public boolean isActive(LocalDateTime now) {
    return !isUsed() && !isInvalidated() && !isExpired(now);
  }

  public void markUsed(LocalDateTime now) {
    this.usedAt = now;
  }

  public void invalidate(LocalDateTime now) {
    this.invalidatedAt = now;
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public String getTokenHash() {
    return tokenHash;
  }

  public LocalDateTime getExpiresAt() {
    return expiresAt;
  }

  public LocalDateTime getUsedAt() {
    return usedAt;
  }

  public LocalDateTime getInvalidatedAt() {
    return invalidatedAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public Long getVersion() {
    return version;
  }
}
