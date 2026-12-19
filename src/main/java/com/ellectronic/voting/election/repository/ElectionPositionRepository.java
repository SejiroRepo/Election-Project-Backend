package com.ellectronic.voting.election.repository;

import com.ellectronic.voting.election.entity.ElectionPosition;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ElectionPositionRepository extends JpaRepository<ElectionPosition, UUID> {

  @EntityGraph(attributePaths = {"election", "createdBy", "updatedBy"})
  List<ElectionPosition> findAllByElectionId(UUID electionId);

  @EntityGraph(attributePaths = {"election", "createdBy", "updatedBy"})
  Optional<ElectionPosition> findByIdAndElectionId(UUID positionId, UUID electionId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from ElectionPosition p where p.id = :positionId and p.election.id = :electionId")
  Optional<ElectionPosition> findByIdAndElectionIdForUpdate(
    @Param("positionId") UUID positionId,
    @Param("electionId") UUID electionId
  );

  boolean existsByElectionIdAndNormalizedName(UUID electionId, String normalizedName);

  boolean existsByElectionIdAndNormalizedNameAndIdNot(UUID electionId, String normalizedName, UUID positionId);

  long countByElectionId(UUID electionId);
}
