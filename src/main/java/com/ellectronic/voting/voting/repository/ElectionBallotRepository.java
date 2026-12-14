package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.ElectionBallot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ElectionBallotRepository extends JpaRepository<ElectionBallot, UUID> {
}
