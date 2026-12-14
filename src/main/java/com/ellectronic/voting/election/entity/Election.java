package com.ellectronic.voting.election.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.election.enums.ElectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "elections")
public class Election {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 150)
  private String title;

  @Column(length = 2000)
  private String description;

  @Column(name = "start_date", nullable = false)
  private LocalDateTime startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDateTime endDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private ElectionStatus status = ElectionStatus.DRAFT;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "created_by", nullable = false)
  private User createdBy;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "updated_by")
  private User updatedBy;

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
    name = "election_categories_mapping",
    joinColumns = @JoinColumn(name = "election_id"),
    inverseJoinColumns = @JoinColumn(name = "category_id"),
    uniqueConstraints = @UniqueConstraint(
      name = "uk_election_category",
      columnNames = {"election_id", "category_id"}
    )
  )
  private Set<ElectionCategory> categories = new HashSet<>();

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Column(name = "published_at")
  private LocalDateTime publishedAt;

  @Column(name = "opened_at")
  private LocalDateTime openedAt;

  @Column(name = "closed_at")
  private LocalDateTime closedAt;

  @Column(name = "cancelled_at")
  private LocalDateTime cancelledAt;

  @Version
  private long version;

  protected Election() {
  }

  public Election(
    String title,
    String description,
    LocalDateTime startDate,
    LocalDateTime endDate,
    User createdBy,
    Set<ElectionCategory> categories,
    LocalDateTime now
  ) {
    this.title = title;
    this.description = description;
    this.startDate = startDate;
    this.endDate = endDate;
    this.createdBy = createdBy;
    this.categories = new HashSet<>(categories);
    this.status = ElectionStatus.DRAFT;
    this.createdAt = now;
    this.updatedAt = now;
  }

  public UUID getId() { return id; }
  public String getTitle() { return title; }
  public String getDescription() { return description; }
  public LocalDateTime getStartDate() { return startDate; }
  public LocalDateTime getEndDate() { return endDate; }
  public ElectionStatus getStatus() { return status; }
  public User getCreatedBy() { return createdBy; }
  public User getUpdatedBy() { return updatedBy; }
  public Set<ElectionCategory> getCategories() { return categories; }
  public LocalDateTime getCreatedAt() { return createdAt; }
  public LocalDateTime getUpdatedAt() { return updatedAt; }
  public LocalDateTime getPublishedAt() { return publishedAt; }
  public LocalDateTime getOpenedAt() { return openedAt; }
  public LocalDateTime getClosedAt() { return closedAt; }
  public LocalDateTime getCancelledAt() { return cancelledAt; }

  public void update(
    String title,
    String description,
    LocalDateTime startDate,
    LocalDateTime endDate,
    Set<ElectionCategory> categories,
    User updatedBy,
    LocalDateTime now
  ) {
    if (title != null) this.title = title;
    if (description != null) this.description = description;
    if (startDate != null) this.startDate = startDate;
    if (endDate != null) this.endDate = endDate;
    if (categories != null) this.categories = new HashSet<>(categories);
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }

  public void publish(User updatedBy, LocalDateTime now) {
    this.status = ElectionStatus.PUBLISHED;
    this.publishedAt = now;
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }

  public void open(User updatedBy, LocalDateTime now) {
    this.status = ElectionStatus.ONGOING;
    this.openedAt = now;
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }

  public void close(User updatedBy, LocalDateTime now) {
    this.status = ElectionStatus.COMPLETED;
    this.closedAt = now;
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }

  public void cancel(User updatedBy, LocalDateTime now) {
    this.status = ElectionStatus.CANCELLED;
    this.cancelledAt = now;
    this.updatedBy = updatedBy;
    this.updatedAt = now;
  }
}
