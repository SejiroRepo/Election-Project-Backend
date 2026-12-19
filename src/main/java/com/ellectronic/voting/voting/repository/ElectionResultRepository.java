package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.List;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;

public interface ElectionResultRepository extends JpaRepository<ElectionResult, UUID> {
  Optional<ElectionResult> findByElectionId(UUID electionId);

  @EntityGraph(attributePaths = "election")
  List<ElectionResult> findAllByResultStatus(ElectionResultStatus resultStatus);

  @Query("""
    SELECT r.election.id
    FROM ElectionResult r
    WHERE r.election.id IN :electionIds
      AND r.resultStatus = :resultStatus
    """)
  Set<UUID> findElectionIdsByElectionIdInAndResultStatus(
    @Param("electionIds") Collection<UUID> electionIds,
    @Param("resultStatus") ElectionResultStatus resultStatus
  );
}
