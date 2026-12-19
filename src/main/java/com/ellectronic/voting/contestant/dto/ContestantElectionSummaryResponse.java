package com.ellectronic.voting.contestant.dto;

import com.ellectronic.voting.election.dto.ElectionSummaryResponse;

import java.util.List;

public record ContestantElectionSummaryResponse(
  ElectionSummaryResponse election,
  List<ContestantAssignedPositionResponse> positions,
  boolean resultsPublished
) {
}
