package com.ellectronic.voting.voting.dto;

import com.ellectronic.voting.contestant.entity.ContestantApplication;

import java.util.UUID;

public record BallotCandidateResponse(
  UUID contestantId,
  String displayName
) {
  public static BallotCandidateResponse from(ContestantApplication contestant) {
    var user = contestant.getUser();
    String displayName = (user.getFirstName() + " " + user.getLastName()).trim();
    return new BallotCandidateResponse(contestant.getId(), displayName);
  }
}
