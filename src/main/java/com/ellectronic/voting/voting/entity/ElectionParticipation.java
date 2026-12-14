package com.ellectronic.voting.voting.entity;

import com.ellectronic.voting.auth.entity.User;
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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "election_participations",
  uniqueConstraints = @UniqueConstraint(
    name = "uk_election_participation_election_voter",
    columnNames = {"election_id", "voter_id"}
  )
)
public class ElectionParticipation {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "election_id", nullable = false)
  private Election election;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "voter_id", nullable = false)
  private User voter;

  @Column(name = "participated_at", nullable = false, updatable = false)
  private LocalDateTime participatedAt;

  @Column(name = "confirmation_reference", nullable = false, unique = true, length = 100)
  private String confirmationReference;

  protected ElectionParticipation() {
  }

  public ElectionParticipation(
    Election election,
    User voter,
    LocalDateTime participatedAt,
    String confirmationReference
  ) {
    this.election = election;
    this.voter = voter;
    this.participatedAt = participatedAt;
    this.confirmationReference = confirmationReference;
  }

  public UUID getId() { return id; }
  public Election getElection() { return election; }
  public User getVoter() { return voter; }
  public LocalDateTime getParticipatedAt() { return participatedAt; }
  public String getConfirmationReference() { return confirmationReference; }
}
