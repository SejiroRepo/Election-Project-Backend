package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.BallotSelection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface BallotSelectionRepository extends JpaRepository<BallotSelection, UUID> {

  @Query("""
    select bs.electionPosition.id as positionId,
           bs.contestant.id as contestantId,
           count(bs.id) as voteCount
    from BallotSelection bs
    where bs.ballot.election.id = :electionId
    group by bs.electionPosition.id, bs.contestant.id
    """)
  List<VoteCountProjection> countVotesByElection(
    @Param("electionId") UUID electionId
  );

  interface VoteCountProjection {
    UUID getPositionId();
    UUID getContestantId();
    long getVoteCount();
  }
}
