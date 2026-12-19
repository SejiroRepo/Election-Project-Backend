package com.ellectronic.voting.reporting.dto;

import com.ellectronic.voting.contestant.dto.ContestantCategorySummaryResponse;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.voting.dto.ElectionPositionResultResponse;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ElectionResultsReportResponse(
  UUID electionId,
  String electionTitle,
  ElectionStatus electionStatus,
  List<ContestantCategorySummaryResponse> categories,
  LocalDateTime startDate,
  LocalDateTime endDate,
  ElectionResultStatus resultStatus,
  boolean verified,
  boolean published,
  LocalDateTime verifiedAt,
  LocalDateTime publishedAt,
  List<ElectionPositionResultResponse> positions
) {
}
