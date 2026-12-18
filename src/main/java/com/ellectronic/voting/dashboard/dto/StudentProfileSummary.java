package com.ellectronic.voting.dashboard.dto;

import com.ellectronic.voting.common.enums.AccountStatus;

import java.util.UUID;

public record StudentProfileSummary(
  UUID id,
  String firstName,
  String lastName,
  String matricNumber,
  AccountStatus accountStatus
) {
}
