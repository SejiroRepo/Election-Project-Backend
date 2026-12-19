package com.ellectronic.voting.election.repository;

import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ElectionPositionCandidateRepository extends JpaRepository<ElectionPositionCandidate, UUID> {

  long countByElectionPositionId(UUID positionId);

  long countByElectionPositionElectionId(UUID electionId);

  boolean existsByElectionPositionIdAndContestantId(UUID positionId, UUID contestantId);

  @EntityGraph(attributePaths = {"contestant", "contestant.user", "contestant.electionCategory"})
  List<ElectionPositionCandidate> findAllByElectionPositionId(UUID positionId);

  @EntityGraph(attributePaths = {
    "electionPosition",
    "contestant",
    "contestant.user",
    "contestant.electionCategory"
  })
  List<ElectionPositionCandidate> findAllByElectionPositionElectionId(UUID electionId);

  @EntityGraph(attributePaths = {"contestant", "contestant.user", "contestant.electionCategory"})
  Optional<ElectionPositionCandidate> findByElectionPositionIdAndContestantId(
    UUID positionId,
    UUID contestantId
  );

  @EntityGraph(attributePaths = {"electionPosition", "electionPosition.election"})
  List<ElectionPositionCandidate> findAllByContestantId(UUID contestantId);
}
