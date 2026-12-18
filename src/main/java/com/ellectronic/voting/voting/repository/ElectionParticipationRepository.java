package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionParticipation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ElectionParticipationRepository
  extends JpaRepository<ElectionParticipation, UUID> {

  Optional<ElectionParticipation> findByElectionIdAndVoterId(UUID electionId, UUID voterId);

  boolean existsByElectionIdAndVoterId(UUID electionId, UUID voterId);

  long countByElectionId(UUID electionId);

  @Query("""
    select distinct p.voter
    from ElectionParticipation p
    where p.election.id = :electionId
      and p.voter.accountStatus = com.ellectronic.voting.common.enums.AccountStatus.ACTIVE
    """)
  java.util.List<com.ellectronic.voting.auth.entity.User> findActiveParticipants(
    @Param("electionId") UUID electionId
  );

  @Query("""
    select count(distinct p)
    from ElectionParticipation p
    join p.voter.roles r
    where p.election.id = :electionId
      and p.voter.accountStatus = com.ellectronic.voting.common.enums.AccountStatus.ACTIVE
      and r.name = com.ellectronic.voting.common.enums.RoleName.STUDENT
    """)
  long countEligibleParticipants(@Param("electionId") UUID electionId);

  @Query("""
    select distinct p.election
    from ElectionParticipation p
    where p.voter.id = :studentId
    """)
  java.util.List<com.ellectronic.voting.election.entity.Election> findParticipatedElections(
    @Param("studentId") UUID studentId
  );
}
