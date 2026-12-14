package com.ellectronic.voting.election.dto;

import jakarta.validation.constraints.Size;

public record UpdateElectionPositionRequest(
  @Size(max = 150) String name,
  @Size(max = 2000) String description
) {}
