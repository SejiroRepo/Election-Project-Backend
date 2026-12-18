package com.ellectronic.voting.audit.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;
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
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "admin_audit_logs")
public class AdminAuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "actor_id", nullable = false)
  private User actor;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 50)
  private AuditAction action;

  @Column(name = "target_entity_type", nullable = false, length = 80)
  private String targetEntityType;

  @Column(name = "target_entity_id", nullable = false)
  private UUID targetEntityId;

  @Column(length = 500)
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private AuditOutcome outcome = AuditOutcome.SUCCESS;

  @Column(name = "safe_metadata", length = 1000)
  private String safeMetadata;

  @Column(name = "occurred_at", nullable = false, updatable = false)
  private LocalDateTime occurredAt;

  protected AdminAuditLog() {
  }

  public AdminAuditLog(
    User actor,
    AuditAction action,
    String targetEntityType,
    UUID targetEntityId,
    String reason
  ) {
    this.actor = actor;
    this.action = action;
    this.targetEntityType = targetEntityType;
    this.targetEntityId = targetEntityId;
    this.reason = reason;
  }

  public AdminAuditLog(
    User actor,
    AuditAction action,
    String targetEntityType,
    UUID targetEntityId,
    String reason,
    AuditOutcome outcome,
    String safeMetadata
  ) {
    this.actor = actor;
    this.action = action;
    this.targetEntityType = targetEntityType;
    this.targetEntityId = targetEntityId;
    this.reason = reason;
    this.outcome = outcome;
    this.safeMetadata = safeMetadata;
  }

  @PrePersist
  protected void onCreate() {
    this.occurredAt = LocalDateTime.now();
  }

  public UUID getId() {
    return id;
  }

  public User getActor() {
    return actor;
  }

  public AuditAction getAction() {
    return action;
  }

  public String getTargetEntityType() {
    return targetEntityType;
  }

  public UUID getTargetEntityId() {
    return targetEntityId;
  }

  public String getReason() {
    return reason;
  }

  public LocalDateTime getOccurredAt() {
    return occurredAt;
  }
  public AuditOutcome getOutcome() { return outcome; }
  public String getSafeMetadata() { return safeMetadata; }
}