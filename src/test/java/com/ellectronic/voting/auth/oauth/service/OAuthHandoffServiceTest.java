package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.dto.LoginResponse;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.entity.OAuthHandoffCode;
import com.ellectronic.voting.auth.oauth.repository.OAuthHandoffCodeRepository;
import com.ellectronic.voting.auth.service.AuthenticationService;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuthHandoffServiceTest {

  @Mock private OAuthHandoffCodeRepository handoffCodeRepository;
  @Mock private AuthenticationService authenticationService;

  private final Clock clock = Clock.fixed(
    Instant.parse("2026-12-29T12:00:00Z"),
    ZoneOffset.UTC
  );
  private final PasswordResetTokenSupport tokenSupport = new PasswordResetTokenSupport();
  private OAuthHandoffService service;

  @BeforeEach
  void setUp() {
    service = new OAuthHandoffService(handoffCodeRepository, authenticationService, tokenSupport, clock);
  }

  @Test
  void issueStoresOnlyHashAndReturnsCryptographicallyRandomCode() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(handoffCodeRepository.saveAndFlush(any(OAuthHandoffCode.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));

    String rawCode = service.issue(student);

    ArgumentCaptor<OAuthHandoffCode> captor = ArgumentCaptor.forClass(OAuthHandoffCode.class);
    verify(handoffCodeRepository).saveAndFlush(captor.capture());
    assertThat(rawCode).hasSize(43);
    assertThat(captor.getValue().getTokenHash()).isEqualTo(tokenSupport.hashToken(rawCode));
    assertThat(captor.getValue().getTokenHash()).isNotEqualTo(rawCode);
    assertThat(captor.getValue().getExpiresAt()).isEqualTo(LocalDateTime.now(clock).plusSeconds(120));
  }

  @Test
  void exchangeConsumesCodeAndRejectsReplay() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    String rawCode = tokenSupport.generateRawToken();
    OAuthHandoffCode storedCode = new OAuthHandoffCode(
      student,
      tokenSupport.hashToken(rawCode),
      LocalDateTime.now(clock).plusSeconds(120)
    );
    LoginResponse expectedResponse = LoginResponse.bearer("application-jwt", null);
    when(handoffCodeRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(storedCode));
    when(handoffCodeRepository.saveAndFlush(storedCode)).thenReturn(storedCode);
    when(authenticationService.issueOAuthLogin(student)).thenReturn(expectedResponse);

    assertThat(service.exchange(rawCode)).isSameAs(expectedResponse);
    assertThat(storedCode.getConsumedAt()).isEqualTo(LocalDateTime.now(clock));
    assertThatThrownBy(() -> service.exchange(rawCode))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessage("The authentication code is invalid or has expired.");
    verify(authenticationService).issueOAuthLogin(student);
  }

  @Test
  void exchangeRejectsExpiredCodeWithoutIssuingJwt() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    String rawCode = tokenSupport.generateRawToken();
    OAuthHandoffCode expiredCode = new OAuthHandoffCode(
      student,
      tokenSupport.hashToken(rawCode),
      LocalDateTime.now(clock).minusSeconds(1)
    );
    when(handoffCodeRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(expiredCode));

    assertThatThrownBy(() -> service.exchange(rawCode))
      .isInstanceOf(BusinessRuleException.class);

    verify(authenticationService, never()).issueOAuthLogin(any(User.class));
  }
}
