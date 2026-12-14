package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.security.entity.Role;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record AdminUserSummaryResponse(
  UUID id,
  String firstName,
  String lastName,
  String matricNumber,
  String email,
  AccountStatus accountStatus,
  Set<String> roles,
  LocalDateTime createdAt,
  LocalDateTime updatedAt
) {

  public static AdminUserSummaryResponse from(User user) {
    return new AdminUserSummaryResponse(
      user.getId(),
      user.getFirstName(),
      user.getLastName(),
      user.getMatricNumber(),
      user.getEmail(),
      user.getAccountStatus(),
      user.getRoles().stream()
        .map(Role::getName)
        .map(Enum::name)
        .collect(Collectors.toCollection(LinkedHashSet::new)),
      user.getCreatedAt(),
      user.getUpdatedAt()
    );
  }
}