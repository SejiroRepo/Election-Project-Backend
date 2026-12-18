package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;
import java.util.UUID;
import java.util.List;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;

public interface ElectionResultRepository extends JpaRepository<ElectionResult, UUID> {
  Optional<ElectionResult> findByElectionId(UUID electionId);

  @EntityGraph(attributePaths = "election")
  List<ElectionResult> findAllByResultStatus(ElectionResultStatus resultStatus);
}
