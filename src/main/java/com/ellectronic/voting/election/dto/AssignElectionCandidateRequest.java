package com.ellectronic.voting.election.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignElectionCandidateRequest(
  @NotNull UUID contestantId
) {}
