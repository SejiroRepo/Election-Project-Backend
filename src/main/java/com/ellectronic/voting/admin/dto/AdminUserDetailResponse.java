package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.student.entity.StudentVerificationDocument;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record AdminUserDetailResponse(
  UUID id,
  String firstName,
  String lastName,
  String matricNumber,
  String email,
  AccountStatus accountStatus,
  Set<String> roles,
  LocalDateTime createdAt,
  LocalDateTime updatedAt,
  StudentVerificationMetadataResponse verificationDocument,
  ContestantApplicationResponse contestantApplication
) {

  public static AdminUserDetailResponse from(
    User user,
    StudentVerificationDocument document,
    ContestantApplicationResponse contestantApplication
  ) {
    return new AdminUserDetailResponse(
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
      user.getUpdatedAt(),
      StudentVerificationMetadataResponse.from(document),
      contestantApplication
    );
  }
}