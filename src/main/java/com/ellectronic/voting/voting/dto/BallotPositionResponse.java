package com.ellectronic.voting.voting.dto;

import com.ellectronic.voting.election.entity.ElectionPosition;

import java.util.List;
import java.util.UUID;

public record BallotPositionResponse(
  UUID positionId,
  String positionName,
  String description,
  List<BallotCandidateResponse> candidates
) {
  public static BallotPositionResponse from(
    ElectionPosition position,
    List<BallotCandidateResponse> candidates
  ) {
    return new BallotPositionResponse(
      position.getId(),
      position.getName(),
      position.getDescription(),
      candidates
    );
  }
}
