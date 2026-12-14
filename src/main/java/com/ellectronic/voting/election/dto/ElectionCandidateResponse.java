package com.ellectronic.voting.election.dto;

import com.ellectronic.voting.contestant.entity.ContestantApplication;

import java.time.LocalDateTime;
import java.util.UUID;

public record ElectionCandidateResponse(
  UUID contestantId,
  UUID userId,
  String firstName,
  String lastName,
  String displayName,
  String matricNumber,
  UUID electionCategoryId,
  String electionCategoryName,
  LocalDateTime assignedAt
) {
  public static ElectionCandidateResponse from(
    ContestantApplication contestant,
    LocalDateTime assignedAt
  ) {
    var user = contestant.getUser();
    var category = contestant.getElectionCategory();
    String displayName = (user.getFirstName() + " " + user.getLastName()).trim();
    return new ElectionCandidateResponse(
      contestant.getId(),
      user.getId(),
      user.getFirstName(),
      user.getLastName(),
      displayName,
      user.getMatricNumber(),
      category == null ? null : category.getId(),
      category == null ? null : category.getName(),
      assignedAt
    );
  }
}
