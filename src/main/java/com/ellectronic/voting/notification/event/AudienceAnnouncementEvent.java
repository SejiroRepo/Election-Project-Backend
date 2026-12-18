package com.ellectronic.voting.notification.event;

import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;

import java.util.UUID;

public record AudienceAnnouncementEvent(
  UUID announcementId,
  AnnouncementRecipientType recipientType,
  UUID electionId,
  String title,
  String message
) {
}
