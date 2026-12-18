package com.ellectronic.voting.voting.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "election_results",
  uniqueConstraints = @UniqueConstraint(
    name = "uk_election_result_election",
    columnNames = {"election_id"}
  )
)
public class ElectionResult {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "election_id", nullable = false)
  private Election election;

  @Enumerated(EnumType.STRING)
  @Column(name = "result_status", nullable = false, length = 30)
  private ElectionResultStatus resultStatus = ElectionResultStatus.UNVERIFIED;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "verified_by")
  private User verifiedBy;

  @Column(name = "verified_at")
  private LocalDateTime verifiedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "published_by")
  private User publishedBy;

  @Column(name = "published_at")
  private LocalDateTime publishedAt;

  @Version
  private long version;

  protected ElectionResult() {
  }

  public ElectionResult(Election election) {
    this.election = election;
  }

  public UUID getId() { return id; }
  public Election getElection() { return election; }
  public ElectionResultStatus getResultStatus() { return resultStatus; }
  public User getVerifiedBy() { return verifiedBy; }
  public LocalDateTime getVerifiedAt() { return verifiedAt; }
  public User getPublishedBy() { return publishedBy; }
  public LocalDateTime getPublishedAt() { return publishedAt; }

  public void verify(User administrator, LocalDateTime now) {
    if (resultStatus == ElectionResultStatus.UNVERIFIED) {
      resultStatus = ElectionResultStatus.VERIFIED;
      verifiedBy = administrator;
      verifiedAt = now;
    }
  }

  public void publish(User administrator, LocalDateTime now) {
    if (resultStatus == ElectionResultStatus.PUBLISHED) {
      return;
    }
    if (resultStatus != ElectionResultStatus.VERIFIED) {
      throw new IllegalStateException("Only verified election results can be published.");
    }
    resultStatus = ElectionResultStatus.PUBLISHED;
    publishedBy = administrator;
    publishedAt = now;
  }
}
