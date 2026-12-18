package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ElectionResultRepository extends JpaRepository<ElectionResult, UUID> {
  Optional<ElectionResult> findByElectionId(UUID electionId);
}
