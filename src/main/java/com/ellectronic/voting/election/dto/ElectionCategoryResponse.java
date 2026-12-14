package com.ellectronic.voting.election.dto;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.election.entity.ElectionCategory;

import java.time.LocalDateTime;
import java.util.UUID;

public record ElectionCategoryResponse(
  UUID id,
  String name,
  LocalDateTime createdAt,
  LocalDateTime updatedAt,
  UserSummaryResponse createdBy
) {

  public static ElectionCategoryResponse from(ElectionCategory category) {
    return new ElectionCategoryResponse(
      category.getId(),
      category.getName(),
      category.getCreatedAt(),
      category.getUpdatedAt(),
      UserSummaryResponse.from(category.getCreatedBy())
    );
  }
}