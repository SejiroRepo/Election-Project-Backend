package com.ellectronic.voting.notification.entity;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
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

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "announcements")
public class Announcement {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 150)
  private String title;

  @Column(nullable = false, length = 2000)
  private String message;

  @Enumerated(EnumType.STRING)
  @Column(name = "recipient_type", nullable = false, length = 40)
  private AnnouncementRecipientType recipientType;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "election_id")
  private Election election;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "created_by", nullable = false)
  private User createdBy;

  @Column(name = "recipient_count", nullable = false)
  private long recipientCount;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  protected Announcement() {
  }

  public Announcement(
    String title,
    String message,
    AnnouncementRecipientType recipientType,
    Election election,
    User createdBy,
    long recipientCount,
    LocalDateTime createdAt
  ) {
    this.title = title;
    this.message = message;
    this.recipientType = recipientType;
    this.election = election;
    this.createdBy = createdBy;
    this.recipientCount = recipientCount;
    this.createdAt = createdAt;
  }

  public UUID getId() { return id; }
  public String getTitle() { return title; }
  public String getMessage() { return message; }
  public AnnouncementRecipientType getRecipientType() { return recipientType; }
  public Election getElection() { return election; }
  public User getCreatedBy() { return createdBy; }
  public long getRecipientCount() { return recipientCount; }
  public LocalDateTime getCreatedAt() { return createdAt; }
}
