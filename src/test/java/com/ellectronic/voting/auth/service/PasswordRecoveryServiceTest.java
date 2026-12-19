package com.ellectronic.voting.auth.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ellectronic.voting.auth.dto.ForgotPasswordRequest;
import com.ellectronic.voting.auth.dto.ResetPasswordRequest;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.email.queue.EmailQueueService;
import com.ellectronic.voting.notification.email.service.EmailNotificationService;
import com.ellectronic.voting.notification.email.service.PasswordResetEmailContentBuilder;
import com.ellectronic.voting.notification.event.PasswordResetRequestedEvent;
import com.ellectronic.voting.security.entity.PasswordResetToken;
import com.ellectronic.voting.security.repository.PasswordResetTokenRepository;
import com.ellectronic.voting.security.service.PasswordService;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordRecoveryServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private PasswordResetTokenRepository tokenRepository;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private EmailQueueService emailQueueService;

  private PasswordService passwordService;
  private PasswordResetTokenSupport tokenSupport;
  private Clock clock;
  private PasswordRecoveryService service;

  @BeforeEach
  void setUp() {
    passwordService = new PasswordService(new BCryptPasswordEncoder());
    tokenSupport = new PasswordResetTokenSupport();
    clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
    service = new PasswordRecoveryService(
      userRepository,
      tokenRepository,
      passwordService,
      tokenSupport,
      eventPublisher,
      clock,
      30L,
      5,
      15L
    );
  }

  @Test
  void nonExistingEmailSilentlyCompletesWithoutIssuingTokenOrEmail() {
    when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

    service.requestPasswordReset(new ForgotPasswordRequest("  MISSING@Example.COM "));

    verify(userRepository).findByEmail("missing@example.com");
    verify(tokenRepository, never()).saveAndFlush(any());
    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void validResetRequestStoresOnlyTokenHashInvalidatesPreviousTokensAndPublishesEmailEvent() {
    User student = TestUsers.student(AccountStatus.ACTIVE, passwordService.encode("OldPassword1"));
    when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(student));
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(tokenRepository.countByUserIdAndCreatedAtAfter(eq(student.getId()), any())).thenReturn(0L);
    when(tokenRepository.saveAndFlush(any(PasswordResetToken.class))).thenAnswer(invocation -> {
      PasswordResetToken token = invocation.getArgument(0);
      TestUsers.assignField(token, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
      return token;
    });

    ListAppender<ILoggingEvent> logAppender = attachLogAppender(PasswordRecoveryService.class);
    try {
      service.requestPasswordReset(new ForgotPasswordRequest("  ADA@Example.com  "));

      ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
      verify(tokenRepository).invalidateActiveTokensForUser(eq(student.getId()), eq(LocalDateTime.now(clock)));
      verify(tokenRepository).saveAndFlush(tokenCaptor.capture());

      ArgumentCaptor<PasswordResetRequestedEvent> eventCaptor =
        ArgumentCaptor.forClass(PasswordResetRequestedEvent.class);
      verify(eventPublisher).publishEvent(eventCaptor.capture());

      PasswordResetToken stored = tokenCaptor.getValue();
      PasswordResetRequestedEvent event = eventCaptor.getValue();

      assertThat(event.rawResetToken()).hasSizeGreaterThanOrEqualTo(40);
      assertThat(stored.getTokenHash()).hasSize(64);
      assertThat(stored.getTokenHash()).isNotEqualTo(event.rawResetToken());
      assertThat(stored.getTokenHash()).isEqualTo(tokenSupport.hashToken(event.rawResetToken()));
      assertThat(stored.getExpiresAt()).isEqualTo(LocalDateTime.now(clock).plusMinutes(30));
      assertThat(event.toString()).doesNotContain(event.rawResetToken());

      assertThat(logAppender.list)
        .extracting(ILoggingEvent::getFormattedMessage)
        .allSatisfy(msg -> assertThat(msg).doesNotContain(event.rawResetToken()));
    } finally {
      detachLogAppender(PasswordRecoveryService.class, logAppender);
    }
  }

  @Test
  void repeatedRequestsBeyondWindowLimitAreSilentlyThrottled() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(student));
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(tokenRepository.countByUserIdAndCreatedAtAfter(eq(student.getId()), any())).thenReturn(5L);

    service.requestPasswordReset(new ForgotPasswordRequest("ada@example.com"));

    verify(tokenRepository, never()).invalidateActiveTokensForUser(any(), any());
    verify(tokenRepository, never()).saveAndFlush(any());
    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void resetPasswordRejectsExpiredInvalidConsumedAndInvalidatedTokens() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    String rawToken = tokenSupport.generateRawToken();
    String tokenHash = tokenSupport.hashToken(rawToken);
    LocalDateTime now = LocalDateTime.now(clock);

    // Invalid (unknown) token
    when(tokenRepository.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "NewPass123", "NewPass123")))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("invalid or has expired");

    // Expired token
    PasswordResetToken expired = new PasswordResetToken(student, tokenHash, now.minusSeconds(1), now.minusMinutes(31));
    when(tokenRepository.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(expired));
    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "NewPass123", "NewPass123")))
      .isInstanceOf(BusinessRuleException.class);

    // Already consumed token
    PasswordResetToken used = new PasswordResetToken(student, tokenHash, now.plusMinutes(20), now.minusMinutes(10));
    used.markUsed(now.minusMinutes(5));
    when(tokenRepository.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(used));
    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "NewPass123", "NewPass123")))
      .isInstanceOf(BusinessRuleException.class);

    // Superseded/invalidated token
    PasswordResetToken invalidated = new PasswordResetToken(student, tokenHash, now.plusMinutes(20), now.minusMinutes(10));
    invalidated.invalidate(now.minusMinutes(2));
    when(tokenRepository.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(invalidated));
    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "NewPass123", "NewPass123")))
      .isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void resetPasswordRejectsInvalidPasswordAndConfirmationMismatchWithoutConsumingToken() {
    String rawToken = tokenSupport.generateRawToken();

    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "NewPass123", "Different123")))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("match");

    assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(rawToken, "short", "short")))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("8 and 72");

    verify(tokenRepository, never()).findByTokenHashForUpdate(any());
  }

  @Test
  void successfulResetUpdatesPasswordPreservesStatusAndRolesAndNeverLogsSecrets() {
    User pendingStudent = TestUsers.student(AccountStatus.PENDING, passwordService.encode("OldPassword1"));
    String rawToken = tokenSupport.generateRawToken();
    String tokenHash = tokenSupport.hashToken(rawToken);
    LocalDateTime now = LocalDateTime.now(clock);
    PasswordResetToken activeToken = new PasswordResetToken(
      pendingStudent, tokenHash, now.plusMinutes(25), now.minusMinutes(5)
    );

    when(tokenRepository.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(activeToken));
    when(userRepository.findByIdForUpdate(pendingStudent.getId())).thenReturn(Optional.of(pendingStudent));
    when(tokenRepository.saveAndFlush(activeToken)).thenReturn(activeToken);
    when(userRepository.save(pendingStudent)).thenReturn(pendingStudent);

    String newPassword = "BrandNewSecretPassword99!";
    ResetPasswordRequest request = new ResetPasswordRequest(rawToken, newPassword, newPassword);
    assertThat(request.toString()).doesNotContain(rawToken).doesNotContain(newPassword);

    ListAppender<ILoggingEvent> logAppender = attachLogAppender(PasswordRecoveryService.class);
    try {
      service.resetPassword(request);

      assertThat(activeToken.isUsed()).isTrue();
      assertThat(activeToken.getUsedAt()).isEqualTo(now);
      assertThat(passwordService.matches(newPassword, pendingStudent.getPasswordHash())).isTrue();
      assertThat(passwordService.matches("OldPassword1", pendingStudent.getPasswordHash())).isFalse();
      assertThat(pendingStudent.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
      assertThat(pendingStudent.hasRole(RoleName.STUDENT)).isTrue();
      assertThat(pendingStudent.hasRole(RoleName.CONTESTANT)).isFalse();

      assertThat(logAppender.list)
        .extracting(ILoggingEvent::getFormattedMessage)
        .allSatisfy(msg -> assertThat(msg).doesNotContain(rawToken).doesNotContain(newPassword));
    } finally {
      detachLogAppender(PasswordRecoveryService.class, logAppender);
    }
  }

  @Test
  void emailNotificationServiceQueuesPasswordResetViaExistingEmailQueueWithoutLeakingTokenInEventKey() {
    PasswordResetEmailContentBuilder contentBuilder =
      new PasswordResetEmailContentBuilder("https://vote.school.edu/reset-password");
    EmailNotificationService emailNotificationService = new EmailNotificationService(
      emailQueueService,
      userRepository,
      null,
      null,
      contentBuilder
    );

    String rawToken = tokenSupport.generateRawToken();
    UUID tokenId = UUID.randomUUID();
    PasswordResetRequestedEvent event = new PasswordResetRequestedEvent(
      UUID.randomUUID(),
      "ada@example.com",
      "Ada",
      rawToken,
      LocalDateTime.now(clock).plusMinutes(30),
      30L,
      "PASSWORD_RESET:" + tokenId
    );

    emailNotificationService.handlePasswordReset(event);

    ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
    ArgumentCaptor<String> eventKeyCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailQueueService).submit(messageCaptor.capture(), eventKeyCaptor.capture());

    EmailMessage sent = messageCaptor.getValue();
    assertThat(sent.recipient()).isEqualTo("ada@example.com");
    assertThat(sent.subject()).isEqualTo("Password Reset Request");
    assertThat(sent.body())
      .contains("https://vote.school.edu/reset-password?token=")
      .contains(rawToken)
      .contains("30 minutes");
    assertThat(eventKeyCaptor.getValue()).doesNotContain(rawToken);
  }

  private ListAppender<ILoggingEvent> attachLogAppender(Class<?> targetClass) {
    Logger logger = (Logger) LoggerFactory.getLogger(targetClass);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    return appender;
  }

  private void detachLogAppender(Class<?> targetClass, ListAppender<ILoggingEvent> appender) {
    Logger logger = (Logger) LoggerFactory.getLogger(targetClass);
    logger.detachAppender(appender);
    appender.stop();
  }
}
