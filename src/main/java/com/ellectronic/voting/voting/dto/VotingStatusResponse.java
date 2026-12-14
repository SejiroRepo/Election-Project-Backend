package com.ellectronic.voting.voting.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record VotingStatusResponse(
  UUID electionId,
  boolean hasVoted,
  LocalDateTime participatedAt,
  String message
) {
}
