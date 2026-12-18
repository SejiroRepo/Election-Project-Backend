package com.ellectronic.voting.notification.repository;

import com.ellectronic.voting.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

  @Query("""
    select n
    from Notification n
    where n.recipient.id = :recipientId
      and (:read is null or n.read = :read)
    """)
  Page<Notification> findByRecipientAndReadFilter(
    @Param("recipientId") UUID recipientId,
    @Param("read") Boolean read,
    Pageable pageable
  );

  Optional<Notification> findByIdAndRecipientId(UUID id, UUID recipientId);

  long countByRecipientIdAndReadFalse(UUID recipientId);

  boolean existsByRecipientIdAndEventKey(UUID recipientId, String eventKey);

  boolean existsByRecipientIdAndAnnouncementId(UUID recipientId, UUID announcementId);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("""
    update Notification n
    set n.read = true, n.readAt = :readAt
    where n.recipient.id = :recipientId and n.read = false
    """)
  int markAllRead(@Param("recipientId") UUID recipientId, @Param("readAt") LocalDateTime readAt);
}
