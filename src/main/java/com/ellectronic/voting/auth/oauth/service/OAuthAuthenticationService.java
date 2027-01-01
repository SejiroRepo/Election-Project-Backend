package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.entity.OAuthAccount;
import com.ellectronic.voting.auth.oauth.repository.OAuthAccountRepository;
import com.ellectronic.voting.student.repository.StudentVerificationDocumentRepository;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.DuplicateResourceException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.PasswordService;
import com.ellectronic.voting.security.user.AccountStatusUserDetailsChecker;
import com.ellectronic.voting.security.user.AppUserDetails;
import com.ellectronic.voting.system.service.SystemSettingService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class OAuthAuthenticationService {

  private final OAuthAccountRepository oauthAccountRepository;
  private final StudentVerificationDocumentRepository verificationDocumentRepository;
  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final OAuthHandoffService handoffService;
  private final OAuthRegistrationTicketService registrationTicketService;
  private final PasswordService passwordService;
  private final SystemSettingService systemSettingService;
  private final ApplicationEventPublisher eventPublisher;
  private final SecureRandom secureRandom = new SecureRandom();

  public OAuthAuthenticationService(
    OAuthAccountRepository oauthAccountRepository,
    StudentVerificationDocumentRepository verificationDocumentRepository,
    UserRepository userRepository,
    RoleRepository roleRepository,
    OAuthHandoffService handoffService,
    OAuthRegistrationTicketService registrationTicketService,
    PasswordService passwordService,
    SystemSettingService systemSettingService,
    ApplicationEventPublisher eventPublisher
  ) {
    this.oauthAccountRepository = oauthAccountRepository;
    this.verificationDocumentRepository = verificationDocumentRepository;
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.handoffService = handoffService;
    this.registrationTicketService = registrationTicketService;
    this.passwordService = passwordService;
    this.systemSettingService = systemSettingService;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public OAuthAuthenticationOutcome authenticate(
    OAuthProvider provider,
    String subject,
    String email,
    boolean emailVerified,
    String firstName,
    String lastName
  ) {
    requireSubject(subject);
    OAuthAccount linkedAccount = oauthAccountRepository
      .findByProviderAndProviderSubjectId(provider, subject)
      .orElse(null);

    if (linkedAccount == null) {
      User pendingStudent = createPendingStudent(provider, subject, email, emailVerified, firstName, lastName);
      String registrationCode = registrationTicketService.issue(pendingStudent);
      return OAuthAuthenticationOutcome.pendingRegistration(registrationCode);
    }

    User linkedUser = linkedAccount.getUser();
    boolean student = linkedUser.hasRole(RoleName.STUDENT);
    boolean hasMatricNumber = linkedUser.getMatricNumber() != null
      && !linkedUser.getMatricNumber().isBlank();
    if (student && linkedUser.getAccountStatus() == AccountStatus.PENDING) {
      if (!hasMatricNumber) {
        return OAuthAuthenticationOutcome.pendingRegistration(registrationTicketService.issue(linkedUser));
      }
      return OAuthAuthenticationOutcome.pendingRegistration(null);
    }
    if (student && linkedUser.getAccountStatus() == AccountStatus.ACTIVE
      && (!hasMatricNumber || !verificationDocumentRepository.existsByUserId(linkedUser.getId()))) {
      throw new DisabledException("Student verification must be completed before account access.");
    }
    if (linkedUser.getAccountStatus() == AccountStatus.PENDING) {
      return OAuthAuthenticationOutcome.pendingRegistration(null);
    }
    new AccountStatusUserDetailsChecker().check(AppUserDetails.from(linkedUser, linkedUser.getEmail()));
    String handoffCode = handoffService.issue(linkedUser);
    return OAuthAuthenticationOutcome.authenticated(handoffCode);
  }

  @Transactional
  public void link(
    UUID userId,
    OAuthProvider provider,
    String subject,
    String email,
    boolean emailVerified
  ) {
    requireSubject(subject);
    User targetUser = userRepository.findById(userId)
      .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found."));
    if (targetUser.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new ConflictException("Only active accounts can link an OAuth provider.");
    }

    OAuthAccount existingIdentity = oauthAccountRepository
      .findByIdentityForUpdate(provider, subject)
      .orElse(null);
    if (existingIdentity != null) {
      if (existingIdentity.getUser().getId().equals(userId)) {
        throw new ConflictException("This provider is already linked to your account.");
      }
      throw new ConflictException("This provider account is already linked to another account.");
    }

    String normalizedEmail = emailVerified ? normalizeEmail(email) : null;
    if (normalizedEmail != null) {
      User emailOwner = userRepository.findByEmail(normalizedEmail).orElse(null);
      if (emailOwner != null && !emailOwner.getId().equals(userId)) {
        throw new ConflictException(
          "This provider email belongs to another account. Accounts are not merged automatically."
        );
      }
    }

    try {
      oauthAccountRepository.saveAndFlush(
        new OAuthAccount(targetUser, provider, subject, normalizedEmail)
      );
    } catch (DataIntegrityViolationException exception) {
      throw new ConflictException("This provider account is already linked to another account.");
    }
  }

  @Transactional(readOnly = true)
  public java.util.List<String> linkedProviders(UUID userId) {
    return oauthAccountRepository.findAllByUserId(userId).stream()
      .map(account -> account.getProvider().name().toLowerCase(Locale.ROOT))
      .sorted()
      .toList();
  }

  @Transactional
  public void unlink(UUID userId, OAuthProvider provider) {
    User user = userRepository.findById(userId)
      .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found."));
    long linkedProviderCount = oauthAccountRepository.countByUserId(userId);
    boolean hasPasswordLogin = user.isPasswordLoginEnabled();

    if (!hasPasswordLogin && linkedProviderCount <= 1) {
      throw new ConflictException("Set a password or link another provider before unlinking this provider.");
    }

    boolean providerLinked = oauthAccountRepository.findAllByUserId(userId).stream()
      .anyMatch(account -> account.getProvider() == provider);
    if (!providerLinked) {
      throw new ResourceNotFoundException("The provider is not linked to this account.");
    }

    oauthAccountRepository.deleteByProviderAndUserId(provider, userId);
  }

  private User createPendingStudent(
    OAuthProvider provider,
    String subject,
    String email,
    boolean emailVerified,
    String firstName,
    String lastName
  ) {
    if (!systemSettingService.isStudentRegistrationEnabled()) {
      throw new BusinessRuleException("Student registration is currently disabled by the administrator.");
    }
    String normalizedEmail = normalizeEmail(email);
    if (!emailVerified || normalizedEmail == null || normalizedEmail.length() > 150) {
      throw new BadCredentialsException("The provider did not return a verified email address.");
    }
    if (userRepository.existsByEmail(normalizedEmail)) {
      throw new DuplicateResourceException(
        "An account with this email already exists. Sign in with that account and link this provider."
      );
    }

    Role studentRole = roleRepository.findByName(RoleName.STUDENT)
      .orElseThrow(() -> new IllegalStateException("STUDENT role has not been initialized."));
    User student = new User(
      normalizedName(firstName, "Student"),
      normalizedName(lastName, "Account"),
      null,
      normalizedEmail,
      passwordService.encode(randomPassword())
    );
    student.setPasswordLoginEnabled(false);
    student.setAccountStatus(AccountStatus.PENDING);
    student.addRole(studentRole);

    try {
      User savedStudent = userRepository.saveAndFlush(student);
      oauthAccountRepository.saveAndFlush(
        new OAuthAccount(savedStudent, provider, subject, normalizedEmail)
      );
      eventPublisher.publishEvent(new NotificationRequestedEvent(
        savedStudent.getId(),
        "Registration submitted",
        "Your student registration was submitted successfully and is awaiting approval.",
        NotificationType.STUDENT_REGISTRATION_SUBMITTED,
        "USER",
        savedStudent.getId(),
        "STUDENT_REGISTRATION:" + savedStudent.getId()
      ));
      return savedStudent;
    } catch (DataIntegrityViolationException exception) {
      throw new DuplicateResourceException(
        "An account with this email or provider identity already exists."
      );
    }
  }

  private String normalizeEmail(String email) {
    return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
  }

  private String normalizedName(String value, String fallback) {
    if (value == null || value.isBlank()) {
      return fallback;
    }
    String normalized = value.trim();
    int codePointCount = normalized.codePointCount(0, normalized.length());
    if (codePointCount > 100) {
      normalized = normalized.substring(0, normalized.offsetByCodePoints(0, 100));
    }
    return normalized;
  }

  private void requireSubject(String subject) {
    if (subject == null || subject.isBlank() || subject.length() > 255) {
      throw new BadCredentialsException("The provider identity is invalid.");
    }
  }

  private String randomPassword() {
    byte[] bytes = new byte[32];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
