package com.ellectronic.voting.contestant.dto;

import com.ellectronic.voting.election.entity.ElectionCategory;

import java.util.UUID;

public record ContestantCategorySummaryResponse(
  UUID id,
  String name
) {

  public static ContestantCategorySummaryResponse from(ElectionCategory category) {
    if (category == null) {
      return null;
    }
    return new ContestantCategorySummaryResponse(category.getId(), category.getName());
  }
}