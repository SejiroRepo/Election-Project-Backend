package com.ellectronic.voting.notification.event;

import com.ellectronic.voting.notification.enums.NotificationType;

import java.util.UUID;

public record NotificationRequestedEvent(
  UUID recipientId,
  String title,
  String message,
  NotificationType notificationType,
  String relatedResourceType,
  UUID relatedResourceId,
  String eventKey
) {
}
