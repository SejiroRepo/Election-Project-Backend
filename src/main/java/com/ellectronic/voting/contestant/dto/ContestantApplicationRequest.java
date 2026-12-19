package com.ellectronic.voting.contestant.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ContestantApplicationRequest(
  @NotNull(message = "Election category ID is required")
  UUID electionCategoryId
) {
}
