package com.ellectronic.voting.notification.dto;

import com.ellectronic.voting.notification.entity.Announcement;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;

import java.time.LocalDateTime;
import java.util.UUID;

public record AnnouncementResponse(
  UUID id,
  String title,
  String message,
  AnnouncementRecipientType recipientType,
  UUID electionId,
  String createdByName,
  long recipientCount,
  LocalDateTime createdAt
) {
  public static AnnouncementResponse from(Announcement announcement) {
    return new AnnouncementResponse(
      announcement.getId(),
      announcement.getTitle(),
      announcement.getMessage(),
      announcement.getRecipientType(),
      announcement.getElection() == null ? null : announcement.getElection().getId(),
      announcement.getCreatedBy().getFirstName() + " " + announcement.getCreatedBy().getLastName(),
      announcement.getRecipientCount(),
      announcement.getCreatedAt()
    );
  }
}
