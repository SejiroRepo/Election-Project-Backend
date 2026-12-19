package com.ellectronic.voting.notification.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.notification.dto.AnnouncementResponse;
import com.ellectronic.voting.notification.dto.CreateAnnouncementRequest;
import com.ellectronic.voting.notification.dto.NotificationResponse;
import com.ellectronic.voting.notification.dto.UnreadNotificationCountResponse;
import com.ellectronic.voting.notification.entity.Announcement;
import com.ellectronic.voting.notification.entity.Notification;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.AudienceAnnouncementEvent;
import com.ellectronic.voting.notification.event.ElectionAnnouncementEvent;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;
import com.ellectronic.voting.notification.repository.AnnouncementRepository;
import com.ellectronic.voting.notification.repository.NotificationRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.system.service.SystemSettingService;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.common.enums.AuditAction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationService {

  private final NotificationRepository notificationRepository;
  private final AnnouncementRepository announcementRepository;
  private final UserRepository userRepository;
  private final ElectionRepository electionRepository;
  private final ElectionParticipationRepository participationRepository;
  private final CurrentUserService currentUserService;
  private final ApplicationEventPublisher eventPublisher;
  private final Clock clock;
  private final AdminAuditService adminAuditService;
  private final SystemSettingService systemSettingService;

  public NotificationService(
    NotificationRepository notificationRepository,
    AnnouncementRepository announcementRepository,
    UserRepository userRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository,
    CurrentUserService currentUserService,
    ApplicationEventPublisher eventPublisher,
    Clock clock
  ) {
    this(
      notificationRepository,
      announcementRepository,
      userRepository,
      electionRepository,
      participationRepository,
      currentUserService,
      eventPublisher,
      clock,
      null,
      null
    );
  }

  public NotificationService(
    NotificationRepository notificationRepository,
    AnnouncementRepository announcementRepository,
    UserRepository userRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository,
    CurrentUserService currentUserService,
    ApplicationEventPublisher eventPublisher,
    Clock clock,
    AdminAuditService adminAuditService
  ) {
    this(
      notificationRepository,
      announcementRepository,
      userRepository,
      electionRepository,
      participationRepository,
      currentUserService,
      eventPublisher,
      clock,
      adminAuditService,
      null
    );
  }

  @Autowired
  public NotificationService(
    NotificationRepository notificationRepository,
    AnnouncementRepository announcementRepository,
    UserRepository userRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository,
    CurrentUserService currentUserService,
    ApplicationEventPublisher eventPublisher,
    Clock clock,
    AdminAuditService adminAuditService,
    SystemSettingService systemSettingService
  ) {
    this.notificationRepository = notificationRepository;
    this.announcementRepository = announcementRepository;
    this.userRepository = userRepository;
    this.electionRepository = electionRepository;
    this.participationRepository = participationRepository;
    this.currentUserService = currentUserService;
    this.eventPublisher = eventPublisher;
    this.clock = clock;
    this.adminAuditService = adminAuditService;
    this.systemSettingService = systemSettingService;
  }

  @Transactional(readOnly = true)
  public PageResponse<NotificationResponse> list(Integer page, Integer size, Boolean read) {
    User recipient = currentUserService.requireAuthenticatedUser();
    int resolvedPage = page == null || page < 0 ? 0 : page;
    int resolvedSize = size == null || size < 1 ? 20 : Math.min(size, 50);
    Page<Notification> result = notificationRepository.findByRecipientAndReadFilter(
      recipient.getId(),
      read,
      PageRequest.of(resolvedPage, resolvedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
    );
    return new PageResponse<>(
      result.getContent().stream().map(NotificationResponse::from).toList(),
      result.getNumber(),
      result.getSize(),
      result.getTotalElements(),
      result.getTotalPages()
    );
  }

  @Transactional
  public NotificationResponse markRead(UUID notificationId) {
    User recipient = currentUserService.requireAuthenticatedUser();
    Notification notification = notificationRepository
      .findByIdAndRecipientId(notificationId, recipient.getId())
      .orElseThrow(() -> new ResourceNotFoundException("Notification was not found."));
    notification.markRead(LocalDateTime.now(clock));
    return NotificationResponse.from(notificationRepository.save(notification));
  }

  @Transactional
  public void markAllRead() {
    User recipient = currentUserService.requireAuthenticatedUser();
    notificationRepository.markAllRead(recipient.getId(), LocalDateTime.now(clock));
  }

  @Transactional(readOnly = true)
  public UnreadNotificationCountResponse unreadCount() {
    User recipient = currentUserService.requireAuthenticatedUser();
    return new UnreadNotificationCountResponse(
      notificationRepository.countByRecipientIdAndReadFalse(recipient.getId())
    );
  }

  @Transactional
  public AnnouncementResponse createAnnouncement(CreateAnnouncementRequest request) {
    if (systemSettingService != null && !systemSettingService.isElectionAnnouncementsEnabled()) {
      throw new com.ellectronic.voting.common.exception.BusinessRuleException(
        "Election announcements are currently disabled by the administrator."
      );
    }
    User creator = currentUserService.requireAuthenticatedUser();
    Election election = null;
    if (request.electionId() != null) {
      election = electionRepository.findById(request.electionId())
        .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    }
    if (request.recipientType() == AnnouncementRecipientType.ELECTION_PARTICIPANTS
      && election == null) {
      throw new com.ellectronic.voting.common.exception.BusinessRuleException(
        "Election participants announcements require an election ID."
      );
    }

    List<User> recipients = recipientsFor(request.recipientType(), election);
    Announcement announcement = announcementRepository.save(new Announcement(
      request.title().trim(),
      request.message().trim(),
      request.recipientType(),
      election,
      creator,
      recipients.size(),
      LocalDateTime.now(clock)
    ));
    if (adminAuditService != null) {
      adminAuditService.record(
        creator,
        AuditAction.ANNOUNCEMENT_CREATE,
        "ANNOUNCEMENT",
        announcement.getId(),
        "Recipient type: " + announcement.getRecipientType().name()
      );
    }

    eventPublisher.publishEvent(new AudienceAnnouncementEvent(
      announcement.getId(),
      announcement.getRecipientType(),
      election == null ? null : election.getId(),
      announcement.getTitle(),
      announcement.getMessage()
    ));
    return AnnouncementResponse.from(announcement);
  }

  @Transactional(readOnly = true)
  public PageResponse<AnnouncementResponse> announcementHistory(
    Integer page,
    Integer size,
    AnnouncementRecipientType recipientType,
    UUID electionId
  ) {
    int resolvedPage = page == null || page < 0 ? 0 : page;
    int resolvedSize = size == null || size < 1 ? 20 : Math.min(size, 50);
    Page<Announcement> result = announcementRepository.findHistory(
      recipientType,
      electionId,
      PageRequest.of(resolvedPage, resolvedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
    );
    return new PageResponse<>(
      result.getContent().stream().map(AnnouncementResponse::from).toList(),
      result.getNumber(),
      result.getSize(),
      result.getTotalElements(),
      result.getTotalPages()
    );
  }

  public void publishDirect(
    UUID recipientId,
    String title,
    String message,
    NotificationType type,
    String resourceType,
    UUID resourceId,
    String eventKey
  ) {
    eventPublisher.publishEvent(new NotificationRequestedEvent(
      recipientId, title, message, type, resourceType, resourceId, eventKey
    ));
  }

  public void publishElection(
    UUID electionId,
    String title,
    String message,
    NotificationType type,
    String eventKey
  ) {
    eventPublisher.publishEvent(new ElectionAnnouncementEvent(
      electionId, title, message, type, eventKey
    ));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleDirect(NotificationRequestedEvent event) {
    if (notificationRepository.existsByRecipientIdAndEventKey(
      event.recipientId(), event.eventKey()
    )) {
      return;
    }
    User recipient = userRepository.findById(event.recipientId()).orElse(null);
    if (recipient == null) {
      return;
    }
    saveNotification(new Notification(
      recipient,
      event.title(),
      event.message(),
      event.notificationType(),
      event.relatedResourceType(),
      event.relatedResourceId(),
      event.eventKey(),
      null,
      LocalDateTime.now(clock)
    ));
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleElection(ElectionAnnouncementEvent event) {
    Election election = electionRepository.findById(event.electionId()).orElse(null);
    if (election == null) {
      return;
    }
    Set<User> recipients = new HashSet<>();
    recipients.addAll(userRepository.findActiveUsersByRole(RoleName.STUDENT));
    recipients.addAll(userRepository.findActiveUsersByRole(RoleName.CONTESTANT));
    saveAudience(recipients, event.title(), event.message(), event.notificationType(),
      "ELECTION", event.electionId(), event.eventKey(), null);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleAudience(AudienceAnnouncementEvent event) {
    Announcement announcement = announcementRepository.findById(event.announcementId()).orElse(null);
    if (announcement == null) {
      return;
    }
    Election election = event.electionId() == null
      ? null
      : electionRepository.findById(event.electionId()).orElse(null);
    for (User recipient : recipientsFor(event.recipientType(), election)) {
      if (notificationRepository.existsByRecipientIdAndAnnouncementId(
        recipient.getId(), announcement.getId()
      )) {
        continue;
      }
      saveNotification(new Notification(
        recipient,
        event.title(),
        event.message(),
        NotificationType.ANNOUNCEMENT,
        election == null ? null : "ELECTION",
        election == null ? null : election.getId(),
        null,
        announcement,
        LocalDateTime.now(clock)
      ));
    }
  }

  private List<User> recipientsFor(AnnouncementRecipientType recipientType, Election election) {
    return switch (recipientType) {
      case ALL_STUDENTS -> userRepository.findActiveUsersByRole(RoleName.STUDENT);
      case ALL_CONTESTANTS -> userRepository.findActiveUsersByRole(RoleName.CONTESTANT);
      case ALL_ADMINS -> {
        Set<User> admins = new HashSet<>();
        admins.addAll(userRepository.findActiveUsersByRole(RoleName.ADMIN));
        admins.addAll(userRepository.findActiveUsersByRole(RoleName.SUPER_ADMIN));
        yield new ArrayList<>(admins);
      }
      case ALL_USERS -> userRepository.findActiveUsers();
      case ELECTION_PARTICIPANTS -> participationRepository.findActiveParticipants(election.getId());
    };
  }

  private void saveAudience(
    Set<User> recipients,
    String title,
    String message,
    NotificationType type,
    String resourceType,
    UUID resourceId,
    String eventKey,
    Announcement announcement
  ) {
    List<Notification> notifications = new ArrayList<>();
    for (User recipient : recipients) {
      if (!notificationRepository.existsByRecipientIdAndEventKey(
        recipient.getId(), eventKey
      )) {
        notifications.add(new Notification(
          recipient, title, message, type, resourceType, resourceId, eventKey,
          announcement, LocalDateTime.now(clock)
        ));
      }
    }
    if (!notifications.isEmpty()) {
      try {
        notificationRepository.saveAll(notifications);
      } catch (DataIntegrityViolationException ignored) {
      }
    }
  }

  private void saveNotification(Notification notification) {
    try {
      notificationRepository.save(notification);
    } catch (DataIntegrityViolationException ignored) {
    }
  }
}
