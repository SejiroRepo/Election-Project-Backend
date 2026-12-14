package com.ellectronic.voting.election.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record CreateElectionRequest(
  @NotBlank @Size(max = 150) String title,
  @Size(max = 2000) String description,
  @NotNull LocalDateTime startDate,
  @NotNull LocalDateTime endDate,
  @NotNull @Size(min = 1) Set<UUID> categoryIds
) {}
