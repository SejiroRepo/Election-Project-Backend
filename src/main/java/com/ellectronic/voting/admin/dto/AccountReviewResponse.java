package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.common.enums.AccountStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record AccountReviewResponse(
  UUID userId,
  AccountStatus accountStatus,
  LocalDateTime updatedAt,
  UserSummaryResponse reviewedBy
) {

  public static AccountReviewResponse from(User user, User reviewer) {
    return new AccountReviewResponse(
      user.getId(),
      user.getAccountStatus(),
      user.getUpdatedAt(),
      UserSummaryResponse.from(reviewer)
    );
  }
}