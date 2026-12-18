package com.ellectronic.voting.notification.event;

import com.ellectronic.voting.notification.enums.NotificationType;

import java.util.UUID;

public record ElectionAnnouncementEvent(
  UUID electionId,
  String title,
  String message,
  NotificationType notificationType,
  String eventKey
) {
}
