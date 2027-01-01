package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.entity.OAuthHandoffCode;
import com.ellectronic.voting.auth.oauth.repository.OAuthHandoffCodeRepository;
import com.ellectronic.voting.auth.service.AuthenticationService;
import com.ellectronic.voting.auth.dto.LoginResponse;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class OAuthHandoffService {

  private static final long EXPIRATION_SECONDS = 120;
  private static final String INVALID_CODE_MESSAGE = "The authentication code is invalid or has expired.";

  private final OAuthHandoffCodeRepository handoffCodeRepository;
  private final AuthenticationService authenticationService;
  private final PasswordResetTokenSupport tokenSupport;
  private final Clock clock;

  public OAuthHandoffService(
    OAuthHandoffCodeRepository handoffCodeRepository,
    AuthenticationService authenticationService,
    PasswordResetTokenSupport tokenSupport,
    Clock clock
  ) {
    this.handoffCodeRepository = handoffCodeRepository;
    this.authenticationService = authenticationService;
    this.tokenSupport = tokenSupport;
    this.clock = clock;
  }

  @Transactional
  public String issue(User user) {
    String rawCode = tokenSupport.generateRawToken();
    LocalDateTime now = LocalDateTime.now(clock);
    handoffCodeRepository.saveAndFlush(new OAuthHandoffCode(
      user,
      tokenSupport.hashToken(rawCode),
      now.plusSeconds(EXPIRATION_SECONDS)
    ));
    return rawCode;
  }

  @Transactional
  public LoginResponse exchange(String rawCode) {
    if (rawCode == null || rawCode.isBlank() || rawCode.length() > 128) {
      throw new BusinessRuleException(INVALID_CODE_MESSAGE);
    }

    String suppliedHash = tokenSupport.hashToken(rawCode);
    OAuthHandoffCode storedCode = handoffCodeRepository.findByTokenHashForUpdate(suppliedHash)
      .orElseThrow(() -> new BusinessRuleException(INVALID_CODE_MESSAGE));
    LocalDateTime now = LocalDateTime.now(clock);

    if (!tokenSupport.hashesMatch(storedCode.getTokenHash(), suppliedHash)
      || storedCode.getConsumedAt() != null
      || !storedCode.getExpiresAt().isAfter(now)) {
      throw new BusinessRuleException(INVALID_CODE_MESSAGE);
    }

    storedCode.consume(now);
    handoffCodeRepository.saveAndFlush(storedCode);
    return authenticationService.issueOAuthLogin(storedCode.getUser());
  }

}
