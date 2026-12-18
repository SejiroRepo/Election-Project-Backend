package com.ellectronic.voting.voting.dto;

import com.ellectronic.voting.voting.enums.ElectionResultStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ElectionResultResponse(
  UUID electionId,
  String electionTitle,
  String electionStatus,
  ElectionResultStatus resultStatus,
  LocalDateTime verifiedAt,
  LocalDateTime publishedAt,
  List<ElectionPositionResultResponse> positions
) {
}
