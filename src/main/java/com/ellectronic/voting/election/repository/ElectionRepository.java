package com.ellectronic.voting.election.repository;

import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.enums.ElectionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ElectionRepository extends JpaRepository<Election, UUID> {

  long countByStatus(ElectionStatus status);

  @Override
  @EntityGraph(attributePaths = {"categories", "createdBy", "updatedBy"})
  Optional<Election> findById(UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Election e where e.id = :id")
  Optional<Election> findByIdForUpdate(@Param("id") UUID id);

  @EntityGraph(attributePaths = "categories")
  Page<Election> findAllByStatus(ElectionStatus status, Pageable pageable);

  @EntityGraph(attributePaths = "categories")
  @Query("select e from Election e where e.status <> com.ellectronic.voting.election.enums.ElectionStatus.DRAFT")
  Page<Election> findVisible(Pageable pageable);

  @EntityGraph(attributePaths = "categories")
  @Query("select e from Election e where e.status = :status and e.status <> com.ellectronic.voting.election.enums.ElectionStatus.DRAFT")
  Page<Election> findVisibleByStatus(@Param("status") ElectionStatus status, Pageable pageable);

  @EntityGraph(attributePaths = "categories")
  @Query("""
    select e from Election e
    where e.status = com.ellectronic.voting.election.enums.ElectionStatus.ONGOING
      and e.startDate <= :now
      and e.endDate >= :now
    order by e.startDate asc
    """)
  java.util.List<Election> findAvailableForVoting(@Param("now") java.time.LocalDateTime now);
}
