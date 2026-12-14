package com.ellectronic.voting.election.dto;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.election.entity.ElectionPosition;

import java.time.LocalDateTime;
import java.util.UUID;

public record ElectionPositionResponse(
  UUID id,
  UUID electionId,
  String name,
  String description,
  long candidateCount,
  UserSummaryResponse createdBy,
  UserSummaryResponse updatedBy,
  LocalDateTime createdAt,
  LocalDateTime updatedAt
) {
  public static ElectionPositionResponse from(ElectionPosition position, long candidateCount) {
    return new ElectionPositionResponse(
      position.getId(),
      position.getElection().getId(),
      position.getName(),
      position.getDescription(),
      candidateCount,
      UserSummaryResponse.from(position.getCreatedBy()),
      UserSummaryResponse.from(position.getUpdatedBy()),
      position.getCreatedAt(),
      position.getUpdatedAt()
    );
  }
}
