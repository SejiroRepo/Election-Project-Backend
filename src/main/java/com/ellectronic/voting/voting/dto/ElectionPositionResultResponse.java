package com.ellectronic.voting.voting.dto;

import java.util.List;
import java.util.UUID;

public record ElectionPositionResultResponse(
  UUID positionId,
  String positionName,
  long totalVotes,
  boolean hasWinner,
  boolean isTie,
  ElectionCandidateResultResponse winner,
  List<ElectionCandidateResultResponse> candidates
) {
}
