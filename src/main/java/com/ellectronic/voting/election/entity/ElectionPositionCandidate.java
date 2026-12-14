package com.ellectronic.voting.election.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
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

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "election_position_candidates",
  uniqueConstraints = @UniqueConstraint(
    name = "uk_position_contestant",
    columnNames = {"position_id", "contestant_id"}
  )
)
public class ElectionPositionCandidate {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "position_id", nullable = false)
  private ElectionPosition electionPosition;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "contestant_id", nullable = false)
  private ContestantApplication contestant;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "assigned_by", nullable = false)
  private User assignedBy;

  @Column(name = "assigned_at", nullable = false, updatable = false)
  private LocalDateTime assignedAt;

  protected ElectionPositionCandidate() {
  }

  public ElectionPositionCandidate(
    ElectionPosition electionPosition,
    ContestantApplication contestant,
    User assignedBy,
    LocalDateTime assignedAt
  ) {
    this.electionPosition = electionPosition;
    this.contestant = contestant;
    this.assignedBy = assignedBy;
    this.assignedAt = assignedAt;
  }

  public UUID getId() { return id; }
  public ElectionPosition getElectionPosition() { return electionPosition; }
  public ContestantApplication getContestant() { return contestant; }
  public User getAssignedBy() { return assignedBy; }
  public LocalDateTime getAssignedAt() { return assignedAt; }
}
