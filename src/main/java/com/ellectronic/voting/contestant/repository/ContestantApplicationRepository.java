package com.ellectronic.voting.contestant.repository;

import com.ellectronic.voting.contestant.entity.ContestantApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ContestantApplicationRepository extends JpaRepository<ContestantApplication, UUID> {

  @EntityGraph(attributePaths = {"electionCategory", "reviewedBy"})
  Optional<ContestantApplication> findByUserId(UUID userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT a FROM ContestantApplication a WHERE a.id = :id")
  Optional<ContestantApplication> findByIdForUpdate(@Param("id") UUID id);

  long count();

  long countByStatus(com.ellectronic.voting.common.enums.ContestantApplicationStatus status);
}