package com.ellectronic.voting.common.dto;

import com.ellectronic.voting.auth.entity.User;

import java.util.UUID;

public record UserSummaryResponse(
  UUID id,
  String firstName,
  String lastName,
  String displayName
) {

  public static UserSummaryResponse from(User user) {
    if (user == null) {
      return null;
    }
    String displayName = (user.getFirstName() + " " + user.getLastName()).trim();
    return new UserSummaryResponse(
      user.getId(),
      user.getFirstName(),
      user.getLastName(),
      displayName
    );
  }
}