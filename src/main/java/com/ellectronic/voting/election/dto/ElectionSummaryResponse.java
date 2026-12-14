package com.ellectronic.voting.election.dto;

import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.enums.ElectionStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ElectionSummaryResponse(
  UUID id,
  String title,
  String description,
  LocalDateTime startDate,
  LocalDateTime endDate,
  ElectionStatus status,
  LocalDateTime publishedAt,
  LocalDateTime openedAt,
  LocalDateTime closedAt,
  LocalDateTime cancelledAt
) {
  public static ElectionSummaryResponse from(Election election) {
    return new ElectionSummaryResponse(
      election.getId(),
      election.getTitle(),
      election.getDescription(),
      election.getStartDate(),
      election.getEndDate(),
      election.getStatus(),
      election.getPublishedAt(),
      election.getOpenedAt(),
      election.getClosedAt(),
      election.getCancelledAt()
    );
  }
}
