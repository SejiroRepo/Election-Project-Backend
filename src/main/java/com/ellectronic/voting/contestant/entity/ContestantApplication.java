package com.ellectronic.voting.contestant.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.election.entity.ElectionCategory;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "contestant_applications",
  uniqueConstraints = {
    @UniqueConstraint(name = "uk_contestant_application_user", columnNames = "user_id")
  }
)
public class ContestantApplication {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, unique = true)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "election_category_id", nullable = false)
  private ElectionCategory electionCategory;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private ContestantApplicationStatus status = ContestantApplicationStatus.PENDING;

  @Column(name = "submitted_at", nullable = false, updatable = false)
  private LocalDateTime submittedAt;

  @Column(name = "reviewed_at")
  private LocalDateTime reviewedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "reviewed_by")
  private User reviewedBy;

  @Column(name = "rejection_reason", length = 500)
  private String rejectionReason;

  @Version
  @Column(nullable = false)
  private Long version;

  protected ContestantApplication() {
  }

  public ContestantApplication(User user, ElectionCategory electionCategory) {
    this(user, electionCategory, null);
  }

  public ContestantApplication(User user, ElectionCategory electionCategory, LocalDateTime submittedAt) {
    this.user = user;
    this.electionCategory = electionCategory;
    this.status = ContestantApplicationStatus.PENDING;
    this.submittedAt = submittedAt;
  }

  @PrePersist
  protected void onCreate() {
    if (this.submittedAt == null) {
      this.submittedAt = LocalDateTime.now();
    }
  }

  public void approve(User reviewer) {
    this.status = ContestantApplicationStatus.APPROVED;
    this.reviewedBy = reviewer;
    this.reviewedAt = LocalDateTime.now();
    this.rejectionReason = null;
  }

  public void reject(User reviewer, String reason) {
    this.status = ContestantApplicationStatus.REJECTED;
    this.reviewedBy = reviewer;
    this.reviewedAt = LocalDateTime.now();
    this.rejectionReason = reason;
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public ElectionCategory getElectionCategory() {
    return electionCategory;
  }

  public ContestantApplicationStatus getStatus() {
    return status;
  }

  public LocalDateTime getSubmittedAt() {
    return submittedAt;
  }

  public LocalDateTime getReviewedAt() {
    return reviewedAt;
  }

  public User getReviewedBy() {
    return reviewedBy;
  }

  public String getRejectionReason() {
    return rejectionReason;
  }

  public Long getVersion() {
    return version;
  }
}