package com.ellectronic.voting.voting.dto;

import com.ellectronic.voting.election.entity.Election;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ElectionBallotResponse(
  UUID electionId,
  String title,
  String description,
  LocalDateTime startDate,
  LocalDateTime endDate,
  boolean hasParticipated,
  List<BallotPositionResponse> positions
) {
  public static ElectionBallotResponse from(
    Election election,
    boolean hasParticipated,
    List<BallotPositionResponse> positions
  ) {
    return new ElectionBallotResponse(
      election.getId(),
      election.getTitle(),
      election.getDescription(),
      election.getStartDate(),
      election.getEndDate(),
      hasParticipated,
      positions
    );
  }
}
