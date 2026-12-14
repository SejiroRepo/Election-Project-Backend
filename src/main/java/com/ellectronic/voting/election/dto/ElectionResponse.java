package com.ellectronic.voting.election.dto;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.enums.ElectionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ElectionResponse(
  UUID id,
  String title,
  String description,
  LocalDateTime startDate,
  LocalDateTime endDate,
  ElectionStatus status,
  List<ElectionCategoryResponse> categories,
  UserSummaryResponse createdBy,
  UserSummaryResponse updatedBy,
  LocalDateTime createdAt,
  LocalDateTime updatedAt,
  LocalDateTime publishedAt,
  LocalDateTime openedAt,
  LocalDateTime closedAt,
  LocalDateTime cancelledAt
) {
  public static ElectionResponse from(Election election) {
    return new ElectionResponse(
      election.getId(),
      election.getTitle(),
      election.getDescription(),
      election.getStartDate(),
      election.getEndDate(),
      election.getStatus(),
      election.getCategories().stream()
        .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
        .map(ElectionCategoryResponse::from)
        .toList(),
      UserSummaryResponse.from(election.getCreatedBy()),
      UserSummaryResponse.from(election.getUpdatedBy()),
      election.getCreatedAt(),
      election.getUpdatedAt(),
      election.getPublishedAt(),
      election.getOpenedAt(),
      election.getClosedAt(),
      election.getCancelledAt()
    );
  }
}
