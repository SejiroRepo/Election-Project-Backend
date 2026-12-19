package com.ellectronic.voting.system.entity;

import com.ellectronic.voting.auth.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "system_settings",
  uniqueConstraints = {
    @UniqueConstraint(name = "uk_system_setting_key", columnNames = "setting_key")
  }
)
public class SystemSetting {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "setting_key", nullable = false, unique = true, length = 100)
  private String settingKey;

  @Column(name = "setting_value", nullable = false, length = 500)
  private String settingValue;

  @Column(length = 500)
  private String description;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "updated_by")
  private User updatedBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Version
  @Column(nullable = false)
  private Long version;

  protected SystemSetting() {
  }

  public SystemSetting(
    String settingKey,
    String settingValue,
    String description,
    User updatedBy,
    LocalDateTime now
  ) {
    this.settingKey = settingKey;
    this.settingValue = settingValue;
    this.description = description;
    this.updatedBy = updatedBy;
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PrePersist
  protected void onCreate() {
    LocalDateTime now = LocalDateTime.now();
    if (this.createdAt == null) {
      this.createdAt = now;
    }
    if (this.updatedAt == null) {
      this.updatedAt = now;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = LocalDateTime.now();
  }

  public void updateValue(String newValue, User actor, LocalDateTime now) {
    this.settingValue = newValue;
    this.updatedBy = actor;
    this.updatedAt = now;
  }

  public UUID getId() {
    return id;
  }

  public String getSettingKey() {
    return settingKey;
  }

  public String getSettingValue() {
    return settingValue;
  }

  public String getDescription() {
    return description;
  }

  public User getUpdatedBy() {
    return updatedBy;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public Long getVersion() {
    return version;
  }
}
