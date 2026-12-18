package com.ellectronic.voting.notification.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.notification.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
  name = "notifications",
  uniqueConstraints = {
    @UniqueConstraint(
      name = "uk_notification_recipient_event",
      columnNames = {"recipient_id", "event_key"}
    ),
    @UniqueConstraint(
      name = "uk_notification_recipient_announcement",
      columnNames = {"recipient_id", "announcement_id"}
    )
  }
)
public class Notification {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "recipient_id", nullable = false)
  private User recipient;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "announcement_id")
  private Announcement announcement;

  @Column(nullable = false, length = 150)
  private String title;

  @Column(nullable = false, length = 2000)
  private String message;

  @Enumerated(EnumType.STRING)
  @Column(name = "notification_type", nullable = false, length = 50)
  private NotificationType notificationType;

  @Column(name = "related_resource_type", length = 100)
  private String relatedResourceType;

  @Column(name = "related_resource_id")
  private UUID relatedResourceId;

  @Column(name = "event_key", length = 255)
  private String eventKey;

  @Column(name = "is_read", nullable = false)
  private boolean read;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "read_at")
  private LocalDateTime readAt;

  protected Notification() {
  }

  public Notification(
    User recipient,
    String title,
    String message,
    NotificationType notificationType,
    String relatedResourceType,
    UUID relatedResourceId,
    String eventKey,
    Announcement announcement,
    LocalDateTime createdAt
  ) {
    this.recipient = recipient;
    this.title = title;
    this.message = message;
    this.notificationType = notificationType;
    this.relatedResourceType = relatedResourceType;
    this.relatedResourceId = relatedResourceId;
    this.eventKey = eventKey;
    this.announcement = announcement;
    this.createdAt = createdAt;
  }

  public UUID getId() { return id; }
  public User getRecipient() { return recipient; }
  public Announcement getAnnouncement() { return announcement; }
  public String getTitle() { return title; }
  public String getMessage() { return message; }
  public NotificationType getNotificationType() { return notificationType; }
  public String getRelatedResourceType() { return relatedResourceType; }
  public UUID getRelatedResourceId() { return relatedResourceId; }
  public boolean isRead() { return read; }
  public LocalDateTime getCreatedAt() { return createdAt; }
  public LocalDateTime getReadAt() { return readAt; }

  public void markRead(LocalDateTime now) {
    if (!read) {
      read = true;
      readAt = now;
    }
  }
}
