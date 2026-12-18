package com.ellectronic.voting.dashboard.dto;

import com.ellectronic.voting.election.dto.ElectionSummaryResponse;

import java.util.List;

public record StudentDashboardResponse(
  StudentProfileSummary profile,
  List<ElectionSummaryResponse> availableElections,
  List<ElectionSummaryResponse> participatedElections,
  List<ElectionSummaryResponse> publishedResults
) {
}
