package com.ellectronic.voting.notification.dto;

import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateAnnouncementRequest(
  @NotBlank @Size(max = 150) String title,
  @NotBlank @Size(max = 2000) String message,
  @NotNull AnnouncementRecipientType recipientType,
  UUID electionId
) {
}
