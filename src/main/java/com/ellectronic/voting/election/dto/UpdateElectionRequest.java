package com.ellectronic.voting.election.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record UpdateElectionRequest(
  @Size(max = 150) String title,
  @Size(max = 2000) String description,
  LocalDateTime startDate,
  LocalDateTime endDate,
  @Size(min = 1) Set<UUID> categoryIds
) {}
