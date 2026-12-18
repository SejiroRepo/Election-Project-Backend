package com.ellectronic.voting.notification.dto;

import com.ellectronic.voting.notification.entity.Notification;
import com.ellectronic.voting.notification.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(
  UUID id,
  String title,
  String message,
  NotificationType notificationType,
  String relatedResourceType,
  UUID relatedResourceId,
  boolean read,
  LocalDateTime createdAt,
  LocalDateTime readAt
) {
  public static NotificationResponse from(Notification notification) {
    return new NotificationResponse(
      notification.getId(),
      notification.getTitle(),
      notification.getMessage(),
      notification.getNotificationType(),
      notification.getRelatedResourceType(),
      notification.getRelatedResourceId(),
      notification.isRead(),
      notification.getCreatedAt(),
      notification.getReadAt()
    );
  }
}
