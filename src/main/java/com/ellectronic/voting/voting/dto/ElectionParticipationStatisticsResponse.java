package com.ellectronic.voting.voting.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ElectionParticipationStatisticsResponse(
  UUID electionId,
  long totalEligibleStudents,
  long totalParticipants,
  long totalNonParticipants,
  BigDecimal participationPercentage
) {
}
