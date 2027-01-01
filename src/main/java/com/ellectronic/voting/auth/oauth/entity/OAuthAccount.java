package com.ellectronic.voting.auth.oauth.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.OAuthProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "oauth_accounts",
  uniqueConstraints = {
    @UniqueConstraint(
      name = "uk_oauth_provider_subject",
      columnNames = {"provider", "provider_subject_id"}
    )
  }
)
public class OAuthAccount {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OAuthProvider provider;

  @Column(name = "provider_subject_id", nullable = false, length = 255)
  private String providerSubjectId;

  @Column(name = "provider_email", length = 150)
  private String providerEmail;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  protected OAuthAccount() {
  }

  public OAuthAccount(User user, OAuthProvider provider, String providerSubjectId, String providerEmail) {
    this.user = user;
    this.provider = provider;
    this.providerSubjectId = providerSubjectId;
    this.providerEmail = providerEmail;
  }

  @PrePersist
  protected void onCreate() {
    LocalDateTime now = LocalDateTime.now();
    createdAt = now;
    updatedAt = now;
  }

  @PreUpdate
  protected void onUpdate() {
    updatedAt = LocalDateTime.now();
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public OAuthProvider getProvider() {
    return provider;
  }

  public String getProviderSubjectId() {
    return providerSubjectId;
  }

  public String getProviderEmail() {
    return providerEmail;
  }
}
