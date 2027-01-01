package com.ellectronic.voting.admin.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AdminContestantCreationRequest(
  @NotNull(message = "Election category ID is required")
  UUID categoryId
) {
}
