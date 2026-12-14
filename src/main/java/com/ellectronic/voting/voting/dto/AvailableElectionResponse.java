package com.ellectronic.voting.voting.dto;

import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.enums.ElectionStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record AvailableElectionResponse(
  UUID electionId,
  String title,
  String description,
  LocalDateTime startDate,
  LocalDateTime endDate,
  ElectionStatus status,
  boolean hasParticipated
) {
  public static AvailableElectionResponse from(Election election, boolean hasParticipated) {
    return new AvailableElectionResponse(
      election.getId(),
      election.getTitle(),
      election.getDescription(),
      election.getStartDate(),
      election.getEndDate(),
      election.getStatus(),
      hasParticipated
    );
  }
}
