package com.ellectronic.voting.voting.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ElectionCandidateResultResponse(
  UUID contestantId,
  String candidateName,
  long votes,
  BigDecimal percentage,
  int rank
) {
}
