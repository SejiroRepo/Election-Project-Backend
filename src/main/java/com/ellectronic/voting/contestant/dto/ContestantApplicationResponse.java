package com.ellectronic.voting.contestant.dto;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.contestant.entity.ContestantApplication;

import java.time.LocalDateTime;
import java.util.UUID;

public record ContestantApplicationResponse(
  UUID id,
  UUID userId,
  ContestantApplicationStatus status,
  ContestantCategorySummaryResponse electionCategory,
  LocalDateTime submittedAt,
  LocalDateTime reviewedAt,
  UserSummaryResponse reviewedBy,
  String rejectionReason
) {

  public static ContestantApplicationResponse from(ContestantApplication application) {
    return new ContestantApplicationResponse(
      application.getId(),
      application.getUser().getId(),
      application.getStatus(),
      ContestantCategorySummaryResponse.from(application.getElectionCategory()),
      application.getSubmittedAt(),
      application.getReviewedAt(),
      UserSummaryResponse.from(application.getReviewedBy()),
      application.getRejectionReason()
    );
  }
}