package com.ellectronic.voting.contestant.dto;

import com.ellectronic.voting.dashboard.dto.StudentProfileSummary;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;

import java.util.List;

public record ContestantDashboardResponse(
  StudentProfileSummary profile,
  ContestantApplicationResponse application,
  List<ContestantElectionSummaryResponse> assignedElections,
  List<ElectionResultResponse> publishedResults
) {
}
