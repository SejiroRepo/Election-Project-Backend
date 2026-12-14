package com.ellectronic.voting.voting.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record VoteConfirmationResponse(
  UUID electionId,
  String confirmationReference,
  LocalDateTime participatedAt,
  String message
) {
}
