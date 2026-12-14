package com.ellectronic.voting.voting.entity;

import com.ellectronic.voting.election.entity.Election;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "election_ballots")
public class ElectionBallot {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "election_id", nullable = false)
  private Election election;

  @Column(name = "ballot_reference", nullable = false, unique = true, length = 100)
  private String ballotReference;

  @Column(name = "submitted_at", nullable = false, updatable = false)
  private LocalDateTime submittedAt;

  protected ElectionBallot() {
  }

  public ElectionBallot(Election election, String ballotReference, LocalDateTime submittedAt) {
    this.election = election;
    this.ballotReference = ballotReference;
    this.submittedAt = submittedAt;
  }

  public UUID getId() { return id; }
  public Election getElection() { return election; }
  public String getBallotReference() { return ballotReference; }
  public LocalDateTime getSubmittedAt() { return submittedAt; }
}
