package com.ellectronic.voting.voting.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VoteSelectionRequest(
  @NotNull(message = "Position ID is required.")
  UUID positionId,

  @NotNull(message = "Contestant ID is required.")
  UUID contestantId
) {
}
