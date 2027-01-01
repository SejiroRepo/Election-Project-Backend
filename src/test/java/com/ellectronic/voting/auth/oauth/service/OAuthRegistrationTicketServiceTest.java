package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.dto.StudentRegistrationResponse;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.entity.OAuthRegistrationTicket;
import com.ellectronic.voting.auth.oauth.repository.OAuthRegistrationTicketRepository;
import com.ellectronic.voting.auth.service.StudentRegistrationService;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuthRegistrationTicketServiceTest {

  @Mock private OAuthRegistrationTicketRepository ticketRepository;
  @Mock private StudentRegistrationService studentRegistrationService;

  private final Clock clock = Clock.fixed(
    Instant.parse("2026-12-29T12:00:00Z"),
    ZoneOffset.UTC
  );
  private final PasswordResetTokenSupport tokenSupport = new PasswordResetTokenSupport();
  private OAuthRegistrationTicketService service;

  @BeforeEach
  void setUp() {
    service = new OAuthRegistrationTicketService(
      ticketRepository,
      studentRegistrationService,
      tokenSupport,
      clock
    );
  }

  @Test
  void registrationTicketIsSingleUseAfterProfileAndDocumentSubmission() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    when(ticketRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(OAuthRegistrationTicket.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));
    String rawTicket = service.issue(student);
    OAuthRegistrationTicket storedTicket = new OAuthRegistrationTicket(
      student,
      tokenSupport.hashToken(rawTicket),
      LocalDateTime.now(clock).plusMinutes(20)
    );
    MockMultipartFile image = new MockMultipartFile(
      "schoolIdImage",
      "school-id.png",
      "image/png",
      new byte[] {1}
    );
    StudentRegistrationResponse expected = new StudentRegistrationResponse(
      student.getId(),
      "STU/1",
      student.getEmail(),
      AccountStatus.PENDING,
      LocalDateTime.now(clock),
      "Verification pending"
    );
    when(ticketRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(storedTicket));
    when(studentRegistrationService.completeOAuthRegistration(student.getId(), "STU/1", image))
      .thenReturn(expected);
    when(ticketRepository.saveAndFlush(storedTicket)).thenReturn(storedTicket);

    assertThat(service.complete(rawTicket, "STU/1", image)).isSameAs(expected);
    assertThat(storedTicket.getConsumedAt()).isEqualTo(LocalDateTime.now(clock));
    assertThatThrownBy(() -> service.complete(rawTicket, "STU/1", image))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessage("The registration code is invalid or has expired.");
    verify(studentRegistrationService).completeOAuthRegistration(student.getId(), "STU/1", image);
  }

  @Test
  void expiredRegistrationTicketCannotCompleteStudentProfile() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    String rawTicket = tokenSupport.generateRawToken();
    OAuthRegistrationTicket expiredTicket = new OAuthRegistrationTicket(
      student,
      tokenSupport.hashToken(rawTicket),
      LocalDateTime.now(clock).minusSeconds(1)
    );
    when(ticketRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(expiredTicket));

    assertThatThrownBy(() -> service.complete(rawTicket, "STU/1", null))
      .isInstanceOf(BusinessRuleException.class);

    verify(studentRegistrationService, never())
      .completeOAuthRegistration(org.mockito.ArgumentMatchers.any(), anyString(), org.mockito.ArgumentMatchers.any());
  }
}
