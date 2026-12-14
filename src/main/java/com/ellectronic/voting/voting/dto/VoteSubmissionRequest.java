package com.ellectronic.voting.voting.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record VoteSubmissionRequest(
  @NotNull(message = "Selections are required.")
  @Valid
  List<VoteSelectionRequest> selections
) {
}
