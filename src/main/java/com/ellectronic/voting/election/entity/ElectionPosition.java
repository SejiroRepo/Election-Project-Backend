package com.ellectronic.voting.election.entity;

import com.ellectronic.voting.auth.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "election_positions",
  uniqueConstraints = @UniqueConstraint(
    name = "uk_election_position_name",
    columnNames = {"election_id", "normalized_name"}
  )
)
public class ElectionPosition {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "election_id", nullable = false)
  private Election election;

  @Column(nullable = false, length = 150)
  private String name;

  @Column(name = "normalized_name", nullable = false, length = 150)
  private String normalizedName;

  @Column(length = 2000)
  private String description;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "created_by", nullable = false)
  private User createdBy;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "updated_by")
  private User updatedBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Version
  private long version;

  protected ElectionPosition() {
  }

  public ElectionPosition(
    Election election,
    String name,
    String normalizedName,
    String description,
    User createdBy,
    LocalDateTime now
  ) {
    this.election = election;
    this.name = name;
    this.normalizedName = normalizedName;
    this.description = description;
    this.createdBy = createdBy;
    this.createdAt = now;
    this.updatedAt = now;
  }

  public void update(String name, String normalizedName, String description, User updatedBy, LocalDateTime now) {
    if (name != null) {
      this.name = name;
      this.normalizedName = normalizedName;
    }
    if (description != null) {
      this.description = description;
    }
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }

  public UUID getId() { return id; }
  public Election getElection() { return election; }
  public String getName() { return name; }
  public String getNormalizedName() { return normalizedName; }
  public String getDescription() { return description; }
  public User getCreatedBy() { return createdBy; }
  public User getUpdatedBy() { return updatedBy; }
  public LocalDateTime getCreatedAt() { return createdAt; }
  public LocalDateTime getUpdatedAt() { return updatedAt; }
}
