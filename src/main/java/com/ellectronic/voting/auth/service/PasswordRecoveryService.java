package com.ellectronic.voting.auth.service;

import com.ellectronic.voting.auth.dto.ForgotPasswordRequest;
import com.ellectronic.voting.auth.dto.ResetPasswordRequest;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.auth.support.IdentifierNormalizer;
import com.ellectronic.voting.auth.support.PasswordPolicy;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.notification.event.PasswordResetRequestedEvent;
import com.ellectronic.voting.security.entity.PasswordResetToken;
import com.ellectronic.voting.security.repository.PasswordResetTokenRepository;
import com.ellectronic.voting.security.service.PasswordService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PasswordRecoveryService {

  public static final String GENERIC_RESET_REQUEST_MESSAGE =
    "If an account with that email address exists, password reset instructions have been sent.";

  private static final String INVALID_OR_EXPIRED_TOKEN_MESSAGE =
    "Password reset token is invalid or has expired.";

  private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);

  private final UserRepository userRepository;
  private final PasswordResetTokenRepository passwordResetTokenRepository;
  private final PasswordService passwordService;
  private final PasswordResetTokenSupport tokenSupport;
  private final ApplicationEventPublisher eventPublisher;
  private final Clock clock;
  private final long tokenExpirationMinutes;
  private final int maxRequestsPerWindow;
  private final long rateLimitWindowMinutes;

  public PasswordRecoveryService(
    UserRepository userRepository,
    PasswordResetTokenRepository passwordResetTokenRepository,
    PasswordService passwordService,
    PasswordResetTokenSupport tokenSupport,
    ApplicationEventPublisher eventPublisher,
    Clock clock,
    @Value("${app.password-reset.token-expiration-minutes:30}") long tokenExpirationMinutes,
    @Value("${app.password-reset.max-requests-per-window:5}") int maxRequestsPerWindow,
    @Value("${app.password-reset.rate-limit-window-minutes:15}") long rateLimitWindowMinutes
  ) {
    this.userRepository = userRepository;
    this.passwordResetTokenRepository = passwordResetTokenRepository;
    this.passwordService = passwordService;
    this.tokenSupport = tokenSupport;
    this.eventPublisher = eventPublisher;
    this.clock = clock;
    this.tokenExpirationMinutes = Math.max(1L, tokenExpirationMinutes);
    this.maxRequestsPerWindow = Math.max(0, maxRequestsPerWindow);
    this.rateLimitWindowMinutes = Math.max(0L, rateLimitWindowMinutes);
  }

  @Transactional
  public void requestPasswordReset(ForgotPasswordRequest request) {
    String normalizedEmail = IdentifierNormalizer.normalizeEmail(request.email());
    if (normalizedEmail == null || normalizedEmail.isBlank()) {
      return;
    }

    Optional<User> optionalUser = userRepository.findByEmail(normalizedEmail);
    if (optionalUser.isEmpty()) {
      return;
    }

    User user = userRepository.findByIdForUpdate(optionalUser.get().getId()).orElse(null);
    if (user == null) {
      return;
    }

    LocalDateTime now = LocalDateTime.now(clock);
    if (maxRequestsPerWindow > 0 && rateLimitWindowMinutes > 0) {
      long recentRequests = passwordResetTokenRepository.countByUserIdAndCreatedAtAfter(
        user.getId(),
        now.minusMinutes(rateLimitWindowMinutes)
      );
      if (recentRequests >= maxRequestsPerWindow) {
        log.info("Password reset request limit reached for user {}", user.getId());
        return;
      }
    }

    passwordResetTokenRepository.invalidateActiveTokensForUser(user.getId(), now);

    String rawToken = tokenSupport.generateRawToken();
    String tokenHash = tokenSupport.hashToken(rawToken);
    LocalDateTime expiresAt = now.plusMinutes(tokenExpirationMinutes);

    PasswordResetToken savedToken = passwordResetTokenRepository.saveAndFlush(
      new PasswordResetToken(user, tokenHash, expiresAt, now)
    );

    if (eventPublisher != null) {
      eventPublisher.publishEvent(new PasswordResetRequestedEvent(
        user.getId(),
        user.getEmail(),
        user.getFirstName(),
        rawToken,
        expiresAt,
        tokenExpirationMinutes,
        "PASSWORD_RESET:" + savedToken.getId()
      ));
    }

    log.info("Password reset requested for user {}", user.getId());
  }

  @Transactional
  public void resetPassword(ResetPasswordRequest request) {
    if (request.token() == null || request.token().isBlank()) {
      throw new BusinessRuleException(INVALID_OR_EXPIRED_TOKEN_MESSAGE);
    }

    if (!request.newPassword().equals(request.confirmPassword())) {
      throw new BusinessRuleException("New password and confirmation do not match.");
    }

    PasswordPolicy.validate(request.newPassword());

    String suppliedHash = tokenSupport.hashToken(request.token().trim());
    PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHashForUpdate(suppliedHash)
      .orElseThrow(() -> new BusinessRuleException(INVALID_OR_EXPIRED_TOKEN_MESSAGE));

    LocalDateTime now = LocalDateTime.now(clock);
    if (!tokenSupport.hashesMatch(resetToken.getTokenHash(), suppliedHash)
      || !resetToken.isActive(now)) {
      throw new BusinessRuleException(INVALID_OR_EXPIRED_TOKEN_MESSAGE);
    }

    User user = userRepository.findByIdForUpdate(resetToken.getUser().getId())
      .orElseThrow(() -> new BusinessRuleException(INVALID_OR_EXPIRED_TOKEN_MESSAGE));

    resetToken.markUsed(now);
    passwordResetTokenRepository.saveAndFlush(resetToken);

    user.setPasswordHash(passwordService.encode(request.newPassword()));
    user.setPasswordLoginEnabled(true);
    userRepository.save(user);

    log.info("Password reset completed for user {}", user.getId());
  }
}
