package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionParticipation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ElectionParticipationRepository
  extends JpaRepository<ElectionParticipation, UUID> {

  Optional<ElectionParticipation> findByElectionIdAndVoterId(UUID electionId, UUID voterId);

  boolean existsByElectionIdAndVoterId(UUID electionId, UUID voterId);
}
