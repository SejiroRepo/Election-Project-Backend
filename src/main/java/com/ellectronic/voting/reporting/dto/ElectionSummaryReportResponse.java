package com.ellectronic.voting.reporting.dto;

import com.ellectronic.voting.contestant.dto.ContestantCategorySummaryResponse;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ElectionSummaryReportResponse(
  UUID electionId,
  String title,
  List<ContestantCategorySummaryResponse> categories,
  ElectionStatus status,
  LocalDateTime startDate,
  LocalDateTime endDate,
  long totalEligibleStudents,
  long totalParticipants,
  BigDecimal participationPercentage,
  long totalPositions,
  long totalCandidates,
  ElectionResultStatus resultStatus,
  boolean resultsPublished,
  LocalDateTime createdAt,
  LocalDateTime publishedAt,
  LocalDateTime resultsPublishedAt
) {
}
