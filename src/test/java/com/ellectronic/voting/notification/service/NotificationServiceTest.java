package com.ellectronic.voting.notification.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.notification.dto.UnreadNotificationCountResponse;
import com.ellectronic.voting.notification.repository.AnnouncementRepository;
import com.ellectronic.voting.notification.repository.NotificationRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

  @Mock private NotificationRepository notificationRepository;
  @Mock private AnnouncementRepository announcementRepository;
  @Mock private UserRepository userRepository;
  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionParticipationRepository participationRepository;
  @Mock private CurrentUserService currentUserService;
  @Mock private ApplicationEventPublisher eventPublisher;

  private NotificationService service;
  private User recipient;

  @BeforeEach
  void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T11:00:00Z"), ZoneOffset.UTC);
    recipient = TestUsers.student(AccountStatus.ACTIVE, "hash");
    TestUsers.assignField(recipient, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    service = new NotificationService(
      notificationRepository,
      announcementRepository,
      userRepository,
      electionRepository,
      participationRepository,
      currentUserService,
      eventPublisher,
      clock
    );
  }

  @Test
  void unreadCountUsesRecipientScopedRepositoryCount() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(recipient);
    when(notificationRepository.countByRecipientIdAndReadFalse(recipient.getId())).thenReturn(5L);

    UnreadNotificationCountResponse response = service.unreadCount();

    assertThat(response.unreadCount()).isEqualTo(5L);
  }

  @Test
  void cannotMarkAnotherUsersNotificationRead() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(recipient);
    when(notificationRepository.findByIdAndRecipientId(any(), any()))
      .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.markRead(UUID.randomUUID()))
      .isInstanceOf(ResourceNotFoundException.class)
      .hasMessageContaining("Notification");
  }

  @Test
  void markAllReadOnlyAffectsAuthenticatedRecipient() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(recipient);

    service.markAllRead();

    verify(notificationRepository).markAllRead(
      eq(recipient.getId()),
      any(java.time.LocalDateTime.class)
    );
  }
}
