package com.ellectronic.voting.voting.repository;

import com.ellectronic.voting.voting.entity.BallotSelection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BallotSelectionRepository extends JpaRepository<BallotSelection, UUID> {
}
