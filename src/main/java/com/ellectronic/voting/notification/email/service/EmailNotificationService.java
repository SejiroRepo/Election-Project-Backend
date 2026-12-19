package com.ellectronic.voting.notification.email.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.email.queue.EmailQueueService;
import com.ellectronic.voting.notification.event.AudienceAnnouncementEvent;
import com.ellectronic.voting.notification.event.ElectionAnnouncementEvent;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;
import com.ellectronic.voting.notification.event.PasswordResetRequestedEvent;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailNotificationService {

  private final EmailQueueService emailQueueService;
  private final UserRepository userRepository;
  private final ElectionRepository electionRepository;
  private final ElectionParticipationRepository participationRepository;
  private final PasswordResetEmailContentBuilder passwordResetEmailContentBuilder;
  private final Set<String> queuedEvents = ConcurrentHashMap.newKeySet();

  public EmailNotificationService(
    EmailQueueService emailQueueService,
    UserRepository userRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository
  ) {
    this(
      emailQueueService,
      userRepository,
      electionRepository,
      participationRepository,
      new PasswordResetEmailContentBuilder("http://localhost:3000/reset-password")
    );
  }

  @Autowired
  public EmailNotificationService(
    EmailQueueService emailQueueService,
    UserRepository userRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository,
    PasswordResetEmailContentBuilder passwordResetEmailContentBuilder
  ) {
    this.emailQueueService = emailQueueService;
    this.userRepository = userRepository;
    this.electionRepository = electionRepository;
    this.participationRepository = participationRepository;
    this.passwordResetEmailContentBuilder = passwordResetEmailContentBuilder;
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleDirect(NotificationRequestedEvent event) {
    User recipient = userRepository.findById(event.recipientId()).orElse(null);
    if (recipient == null) {
      return;
    }
    String eventKey = event.eventKey() + ":email:" + recipient.getId();
    if (!recipientEmailAvailable(recipient) || !queuedEvents.add(eventKey)) {
      return;
    }
    emailQueueService.submit(
      new EmailMessage(
        recipient.getEmail(),
        event.title(),
        event.message() + "\n\nStudent Vote",
        false
      ),
      eventKey
    );
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleElection(ElectionAnnouncementEvent event) {
    Election election = electionRepository.findById(event.electionId()).orElse(null);
    if (election == null) {
      return;
    }
    Set<User> recipients = new HashSet<>();
    recipients.addAll(userRepository.findActiveUsersByRole(RoleName.STUDENT));
    recipients.addAll(userRepository.findActiveUsersByRole(RoleName.CONTESTANT));
    queueForRecipients(recipients, event.title(),
      event.message() + "\n\nStudent Vote",
      event.eventKey() + ":email");
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handleAudience(AudienceAnnouncementEvent event) {
    Election election = event.electionId() == null
      ? null
      : electionRepository.findById(event.electionId()).orElse(null);
    if (event.recipientType() == AnnouncementRecipientType.ELECTION_PARTICIPANTS
      && election == null) {
      return;
    }

    List<User> recipients = recipientsFor(event.recipientType(), election);
    queueForRecipients(
      new HashSet<>(recipients),
      event.title(),
      event.message() + "\n\nStudent Vote",
      "ANNOUNCEMENT:" + event.announcementId() + ":email"
    );
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void handlePasswordReset(PasswordResetRequestedEvent event) {
    if (event == null || event.recipientEmail() == null || event.recipientEmail().isBlank()) {
      return;
    }
    String eventKey = event.eventKey() + ":email";
    if (!queuedEvents.add(eventKey)) {
      return;
    }
    EmailMessage message = passwordResetEmailContentBuilder.build(event);
    emailQueueService.submit(message, eventKey);
  }

  private List<User> recipientsFor(
    AnnouncementRecipientType recipientType,
    Election election
  ) {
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

  private void queueForRecipients(
    Set<User> recipients,
    String subject,
    String body,
    String eventKey
  ) {
    for (User recipient : recipients) {
      if (!recipientEmailAvailable(recipient)) {
        continue;
      }
      String recipientEventKey = eventKey + ":" + recipient.getId();
      if (!queuedEvents.add(recipientEventKey)) {
        continue;
      }
      emailQueueService.submit(
        new EmailMessage(recipient.getEmail(), subject, body, false),
        recipientEventKey
      );
    }
  }

  private boolean recipientEmailAvailable(User recipient) {
    return recipient.getEmail() != null && !recipient.getEmail().isBlank();
  }
}
