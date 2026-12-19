package com.ellectronic.voting.contestant.dto;

import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;

import java.time.LocalDateTime;
import java.util.UUID;

public record ContestantAssignedPositionResponse(
  UUID positionId,
  String positionName,
  String positionDescription,
  LocalDateTime assignedAt
) {

  public static ContestantAssignedPositionResponse from(ElectionPositionCandidate assignment) {
    ElectionPosition position = assignment.getElectionPosition();
    return new ContestantAssignedPositionResponse(
      position.getId(),
      position.getName(),
      position.getDescription(),
      assignment.getAssignedAt()
    );
  }
}
