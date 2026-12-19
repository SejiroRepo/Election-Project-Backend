package com.ellectronic.voting.notification.event;

import java.time.LocalDateTime;
import java.util.UUID;

public record PasswordResetRequestedEvent(
  UUID userId,
  String recipientEmail,
  String recipientFirstName,
  String rawResetToken,
  LocalDateTime expiresAt,
  long expirationMinutes,
  String eventKey
) {

  @Override
  public String toString() {
    return "PasswordResetRequestedEvent[userId=" + userId
      + ", rawResetToken=[REDACTED], expiresAt=" + expiresAt
      + ", eventKey=" + eventKey + "]";
  }
}
