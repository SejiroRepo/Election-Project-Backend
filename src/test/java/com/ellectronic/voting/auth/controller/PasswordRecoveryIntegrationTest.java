package com.ellectronic.voting.auth.controller;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ellectronic.voting.auth.dto.ResetPasswordRequest;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.auth.service.PasswordRecoveryService;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.email.queue.EmailJobProcessor;
import com.ellectronic.voting.notification.email.sender.EmailSender;
import com.ellectronic.voting.security.entity.PasswordResetToken;
import com.ellectronic.voting.security.repository.PasswordResetTokenRepository;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.PasswordService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordRecoveryIntegrationTest {

  private static final Pattern TOKEN_LINE_PATTERN = Pattern.compile("Reset token: ([A-Za-z0-9_-]+)");

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private PasswordResetTokenRepository tokenRepository;
  @Autowired private PasswordService passwordService;
  @Autowired private PasswordResetTokenSupport tokenSupport;
  @Autowired private PasswordRecoveryService passwordRecoveryService;
  @Autowired private RoleRepository roleRepository;

  @MockitoBean
  private EmailSender emailSender;

  @Test
  void forgotAndResetPasswordFlowDeliversEmailStoresOnlyHashUpdatesPasswordAndPreventsReuse() throws Exception {
    String suffix = randomSuffix();
    String email = "recover-" + suffix + "@test.local";
    String matric = "STU/PR" + suffix.toUpperCase();
    User student = createStudent(matric, email, AccountStatus.ACTIVE, "InitialPass123");

    ListAppender<ILoggingEvent> recoveryLogs = attachAppender(PasswordRecoveryService.class);
    ListAppender<ILoggingEvent> emailLogs = attachAppender(EmailJobProcessor.class);

    try {
      // Non-existing account receives the exact same generic response
      mockMvc.perform(post("/api/auth/forgot-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"nobody-" + suffix + "@test.local\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value(PasswordRecoveryService.GENERIC_RESET_REQUEST_MESSAGE));

      // Existing account receives the exact same generic response (uppercase email normalized)
      mockMvc.perform(post("/api/auth/forgot-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"" + email.toUpperCase() + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value(PasswordRecoveryService.GENERIC_RESET_REQUEST_MESSAGE));

      // Wait for async email queue delivery via mocked EmailSender
      ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
      verify(emailSender, timeout(5000).atLeastOnce()).send(messageCaptor.capture());

      EmailMessage resetEmail = messageCaptor.getAllValues().stream()
        .filter(msg -> email.equals(msg.recipient()))
        .findFirst()
        .orElseThrow();
      String rawToken = extractToken(resetEmail.body());

      // Database stores ONLY the hash, never the raw token
      List<PasswordResetToken> storedTokens = tokenRepository.findAllByUserId(student.getId());
      assertThat(storedTokens).hasSize(1);
      assertThat(storedTokens.get(0).getTokenHash()).isEqualTo(tokenSupport.hashToken(rawToken));
      assertThat(storedTokens.get(0).getTokenHash()).isNotEqualTo(rawToken);

      // Issue a second reset request -> supersedes/invalidates the first token
      mockMvc.perform(post("/api/auth/forgot-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"" + email + "\"}"))
        .andExpect(status().isOk());

      verify(emailSender, timeout(5000).atLeast(2)).send(messageCaptor.capture());
      List<EmailMessage> userEmails = messageCaptor.getAllValues().stream()
        .filter(msg -> email.equals(msg.recipient()))
        .toList();
      String latestRawToken = extractToken(userEmails.get(userEmails.size() - 1).body());
      assertThat(latestRawToken).isNotEqualTo(rawToken);

      // Superseded first token is rejected
      mockMvc.perform(post("/api/auth/reset-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"UpdatedPass123\",\"confirmPassword\":\"UpdatedPass123\"}"))
        .andExpect(status().isBadRequest());

      // Invalid password rejected by validation rules without consuming latest token
      mockMvc.perform(post("/api/auth/reset-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"token\":\"" + latestRawToken + "\",\"newPassword\":\"short\",\"confirmPassword\":\"short\"}"))
        .andExpect(status().isBadRequest());

      // Valid reset with latest token succeeds
      String newPassword = "UpdatedSecretPassword99!";
      mockMvc.perform(post("/api/auth/reset-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"token\":\"" + latestRawToken + "\",\"newPassword\":\"" + newPassword + "\",\"confirmPassword\":\"" + newPassword + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

      // Consumed token cannot be reused
      mockMvc.perform(post("/api/auth/reset-password")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"token\":\"" + latestRawToken + "\",\"newPassword\":\"AnotherPass123\",\"confirmPassword\":\"AnotherPass123\"}"))
        .andExpect(status().isBadRequest());

      // Old password fails login; new password succeeds login
      mockMvc.perform(post("/api/auth/student-login")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"matricNumber\":\"" + matric + "\",\"password\":\"InitialPass123\"}"))
        .andExpect(status().isUnauthorized());

      mockMvc.perform(post("/api/auth/student-login")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"matricNumber\":\"" + matric + "\",\"password\":\"" + newPassword + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

      // Verify account status and roles are unchanged
      User reloaded = userRepository.findWithAuthoritiesById(student.getId()).orElseThrow();
      assertThat(reloaded.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
      assertThat(reloaded.hasRole(RoleName.STUDENT)).isTrue();
      assertThat(reloaded.hasRole(RoleName.CONTESTANT)).isFalse();

      // Verify neither raw tokens nor passwords ever appeared in logs
      List<String> allLogs = new ArrayList<>();
      recoveryLogs.list.forEach(event -> allLogs.add(event.getFormattedMessage()));
      emailLogs.list.forEach(event -> allLogs.add(event.getFormattedMessage()));
      assertThat(allLogs).allSatisfy(line ->
        assertThat(line)
          .doesNotContain(rawToken)
          .doesNotContain(latestRawToken)
          .doesNotContain(newPassword)
      );
    } finally {
      detachAppender(PasswordRecoveryService.class, recoveryLogs);
      detachAppender(EmailJobProcessor.class, emailLogs);
    }
  }

  @Test
  void passwordRecoveryDoesNotActivatePendingAccountOrChangeRoles() throws Exception {
    String suffix = randomSuffix();
    String email = "pending-" + suffix + "@test.local";
    String matric = "STU/PP" + suffix.toUpperCase();
    User pending = createStudent(matric, email, AccountStatus.PENDING, "InitialPass123");

    String rawToken = tokenSupport.generateRawToken();
    LocalDateTime now = LocalDateTime.now();
    tokenRepository.saveAndFlush(new PasswordResetToken(
      pending,
      tokenSupport.hashToken(rawToken),
      now.plusMinutes(20),
      now
    ));

    mockMvc.perform(post("/api/auth/reset-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"ResetPending123\",\"confirmPassword\":\"ResetPending123\"}"))
      .andExpect(status().isOk());

    User reloaded = userRepository.findWithAuthoritiesById(pending.getId()).orElseThrow();
    assertThat(reloaded.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
    assertThat(reloaded.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(passwordService.matches("ResetPending123", reloaded.getPasswordHash())).isTrue();

    // Still cannot log in because account remains PENDING
    mockMvc.perform(post("/api/auth/student-login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"matricNumber\":\"" + matric + "\",\"password\":\"ResetPending123\"}"))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void expiredAndInvalidTokensAreRejected() throws Exception {
    String suffix = randomSuffix();
    User student = createStudent("STU/EX" + suffix.toUpperCase(), "expired-" + suffix + "@test.local", AccountStatus.ACTIVE, "InitialPass123");
    String expiredToken = tokenSupport.generateRawToken();
    LocalDateTime now = LocalDateTime.now();
    tokenRepository.saveAndFlush(new PasswordResetToken(
      student,
      tokenSupport.hashToken(expiredToken),
      now.minusMinutes(1),
      now.minusMinutes(31)
    ));

    mockMvc.perform(post("/api/auth/reset-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"" + expiredToken + "\",\"newPassword\":\"ValidNewPass123\",\"confirmPassword\":\"ValidNewPass123\"}"))
      .andExpect(status().isBadRequest());

    mockMvc.perform(post("/api/auth/reset-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"completely-invalid-token\",\"newPassword\":\"ValidNewPass123\",\"confirmPassword\":\"ValidNewPass123\"}"))
      .andExpect(status().isBadRequest());
  }

  @Test
  void concurrentResetAttemptsCannotReuseSameToken() throws Exception {
    String suffix = randomSuffix();
    User student = createStudent("STU/CC" + suffix.toUpperCase(), "concurrent-" + suffix + "@test.local", AccountStatus.ACTIVE, "InitialPass123");
    String rawToken = tokenSupport.generateRawToken();
    LocalDateTime now = LocalDateTime.now();
    tokenRepository.saveAndFlush(new PasswordResetToken(
      student,
      tokenSupport.hashToken(rawToken),
      now.plusMinutes(30),
      now
    ));

    int threads = 5;
    CountDownLatch ready = new CountDownLatch(threads);
    CountDownLatch start = new CountDownLatch(1);
    AtomicInteger successes = new AtomicInteger(0);
    AtomicInteger failures = new AtomicInteger(0);

    ExecutorService executor = Executors.newFixedThreadPool(threads);
    try {
      List<Future<?>> futures = new ArrayList<>();
      for (int i = 0; i < threads; i++) {
        final String candidatePassword = "ConcurrentPass" + i + "!";
        futures.add(executor.submit(() -> {
          ready.countDown();
          try {
            start.await(5, TimeUnit.SECONDS);
            passwordRecoveryService.resetPassword(
              new ResetPasswordRequest(rawToken, candidatePassword, candidatePassword)
            );
            successes.incrementAndGet();
          } catch (Exception exception) {
            failures.incrementAndGet();
          }
        }));
      }

      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      start.countDown();
      for (Future<?> future : futures) {
        future.get(10, TimeUnit.SECONDS);
      }
    } finally {
      executor.shutdownNow();
    }

    assertThat(successes.get()).isEqualTo(1);
    assertThat(failures.get()).isEqualTo(threads - 1);

    PasswordResetToken stored = tokenRepository.findByTokenHash(tokenSupport.hashToken(rawToken)).orElseThrow();
    assertThat(stored.isUsed()).isTrue();
  }

  private User createStudent(String matricNumber, String email, AccountStatus status, String rawPassword) {
    User user = new User("Test", "Student", matricNumber, email, passwordService.encode(rawPassword));
    user.setAccountStatus(status);
    user.addRole(roleRepository.findByName(RoleName.STUDENT).orElseThrow());
    return userRepository.save(user);
  }

  private String extractToken(String emailBody) {
    Matcher matcher = TOKEN_LINE_PATTERN.matcher(emailBody);
    assertThat(matcher.find()).as("Reset token should be present in email body").isTrue();
    return matcher.group(1);
  }

  private String randomSuffix() {
    return UUID.randomUUID().toString().substring(0, 8);
  }

  private ListAppender<ILoggingEvent> attachAppender(Class<?> targetClass) {
    Logger logger = (Logger) LoggerFactory.getLogger(targetClass);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    return appender;
  }

  private void detachAppender(Class<?> targetClass, ListAppender<ILoggingEvent> appender) {
    Logger logger = (Logger) LoggerFactory.getLogger(targetClass);
    logger.detachAppender(appender);
    appender.stop();
  }
}
