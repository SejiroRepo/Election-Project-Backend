package com.ellectronic.voting.voting.entity;

import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.election.entity.ElectionPosition;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(
  name = "ballot_selections",
  uniqueConstraints = @UniqueConstraint(
    name = "uk_ballot_position",
    columnNames = {"ballot_id", "position_id"}
  )
)
public class BallotSelection {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "ballot_id", nullable = false)
  private ElectionBallot ballot;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "position_id", nullable = false)
  private ElectionPosition electionPosition;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "contestant_id", nullable = false)
  private ContestantApplication contestant;

  protected BallotSelection() {
  }

  public BallotSelection(
    ElectionBallot ballot,
    ElectionPosition electionPosition,
    ContestantApplication contestant
  ) {
    this.ballot = ballot;
    this.electionPosition = electionPosition;
    this.contestant = contestant;
  }

  public UUID getId() { return id; }
  public ElectionBallot getBallot() { return ballot; }
  public ElectionPosition getElectionPosition() { return electionPosition; }
  public ContestantApplication getContestant() { return contestant; }
}
