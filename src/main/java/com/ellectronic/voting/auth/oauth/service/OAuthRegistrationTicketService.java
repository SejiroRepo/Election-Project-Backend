package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.entity.OAuthRegistrationTicket;
import com.ellectronic.voting.auth.oauth.repository.OAuthRegistrationTicketRepository;
import com.ellectronic.voting.auth.service.StudentRegistrationService;
import com.ellectronic.voting.auth.support.PasswordResetTokenSupport;
import com.ellectronic.voting.auth.dto.StudentRegistrationResponse;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class OAuthRegistrationTicketService {

  private static final long EXPIRATION_MINUTES = 20;
  private static final String INVALID_TICKET_MESSAGE = "The registration code is invalid or has expired.";

  private final OAuthRegistrationTicketRepository ticketRepository;
  private final StudentRegistrationService studentRegistrationService;
  private final PasswordResetTokenSupport tokenSupport;
  private final Clock clock;

  public OAuthRegistrationTicketService(
    OAuthRegistrationTicketRepository ticketRepository,
    StudentRegistrationService studentRegistrationService,
    PasswordResetTokenSupport tokenSupport,
    Clock clock
  ) {
    this.ticketRepository = ticketRepository;
    this.studentRegistrationService = studentRegistrationService;
    this.tokenSupport = tokenSupport;
    this.clock = clock;
  }

  @Transactional
  public String issue(User user) {
    String rawToken = tokenSupport.generateRawToken();
    LocalDateTime now = LocalDateTime.now(clock);
    ticketRepository.invalidateActiveForUser(user.getId(), now);
    ticketRepository.saveAndFlush(new OAuthRegistrationTicket(
      user,
      tokenSupport.hashToken(rawToken),
      now.plusMinutes(EXPIRATION_MINUTES)
    ));
    return rawToken;
  }

  @Transactional
  public StudentRegistrationResponse complete(
    String rawToken,
    String matricNumber,
    MultipartFile schoolIdImage
  ) {
    if (rawToken == null || rawToken.isBlank() || rawToken.length() > 128) {
      throw new BusinessRuleException(INVALID_TICKET_MESSAGE);
    }

    String suppliedHash = tokenSupport.hashToken(rawToken);
    OAuthRegistrationTicket ticket = ticketRepository.findByTokenHashForUpdate(suppliedHash)
      .orElseThrow(() -> new BusinessRuleException(INVALID_TICKET_MESSAGE));
    LocalDateTime now = LocalDateTime.now(clock);
    if (!tokenSupport.hashesMatch(ticket.getTokenHash(), suppliedHash)
      || ticket.getConsumedAt() != null
      || !ticket.getExpiresAt().isAfter(now)) {
      throw new BusinessRuleException(INVALID_TICKET_MESSAGE);
    }

    User user = ticket.getUser();
    StudentRegistrationResponse response = studentRegistrationService.completeOAuthRegistration(
      user.getId(),
      matricNumber,
      schoolIdImage
    );
    ticket.consume(now);
    ticketRepository.saveAndFlush(ticket);
    return response;
  }
}
