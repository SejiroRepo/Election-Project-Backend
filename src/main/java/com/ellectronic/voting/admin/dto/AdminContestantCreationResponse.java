package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.contestant.dto.ContestantCategorySummaryResponse;
import com.ellectronic.voting.contestant.entity.ContestantApplication;

import java.util.UUID;

public record AdminContestantCreationResponse(
  UUID studentId,
  String studentName,
  String matricNumber,
  UUID contestantApplicationId,
  ContestantCategorySummaryResponse electionCategory,
  ContestantApplicationStatus status,
  boolean contestantRoleAssigned
) {
  public static AdminContestantCreationResponse from(
    ContestantApplication application,
    boolean contestantRoleAssigned
  ) {
    var student = application.getUser();
    return new AdminContestantCreationResponse(
      student.getId(),
      (student.getFirstName() + " " + student.getLastName()).trim(),
      student.getMatricNumber(),
      application.getId(),
      ContestantCategorySummaryResponse.from(application.getElectionCategory()),
      application.getStatus(),
      contestantRoleAssigned
    );
  }
}
