package com.ellectronic.voting.reporting.dto;

import com.ellectronic.voting.election.enums.ElectionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ElectionParticipationReportResponse(
  UUID electionId,
  String electionTitle,
  ElectionStatus electionStatus,
  LocalDateTime startDate,
  LocalDateTime endDate,
  long totalEligibleStudents,
  long totalParticipants,
  long totalNonParticipants,
  BigDecimal participationPercentage
) {
}
