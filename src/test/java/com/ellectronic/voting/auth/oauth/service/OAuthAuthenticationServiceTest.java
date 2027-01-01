package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.entity.OAuthAccount;
import com.ellectronic.voting.auth.oauth.repository.OAuthAccountRepository;
import com.ellectronic.voting.student.repository.StudentVerificationDocumentRepository;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.DuplicateResourceException;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.PasswordService;
import com.ellectronic.voting.system.service.SystemSettingService;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuthAuthenticationServiceTest {

  @Mock private OAuthAccountRepository oauthAccountRepository;
  @Mock private StudentVerificationDocumentRepository verificationDocumentRepository;
  @Mock private UserRepository userRepository;
  @Mock private RoleRepository roleRepository;
  @Mock private OAuthHandoffService handoffService;
  @Mock private OAuthRegistrationTicketService registrationTicketService;
  @Mock private PasswordService passwordService;
  @Mock private SystemSettingService systemSettingService;
  @Mock private ApplicationEventPublisher eventPublisher;

  private OAuthAuthenticationService service;

  @BeforeEach
  void setUp() {
    service = new OAuthAuthenticationService(
      oauthAccountRepository,
      verificationDocumentRepository,
      userRepository,
      roleRepository,
      handoffService,
      registrationTicketService,
      passwordService,
      systemSettingService,
      eventPublisher
    );
    lenient().when(oauthAccountRepository.findByProviderAndProviderSubjectId(any(), anyString()))
      .thenReturn(Optional.empty());
  }

  @Test
  void newVerifiedGoogleIdentityCreatesPendingStudentAndLimitedRegistrationTicket() {
    User savedUser = new User("Ada", "Okeke", null, "ada@example.com", "hashed-random-password");
    when(systemSettingService.isStudentRegistrationEnabled()).thenReturn(true);
    when(userRepository.existsByEmail("ada@example.com")).thenReturn(false);
    when(roleRepository.findByName(RoleName.STUDENT))
      .thenReturn(Optional.of(TestUsers.roleWithPermission(RoleName.STUDENT, PermissionName.STUDENT_VIEW)));
    when(passwordService.encode(anyString())).thenReturn("hashed-random-password");
    when(userRepository.saveAndFlush(any(User.class))).thenReturn(savedUser);
    when(registrationTicketService.issue(savedUser)).thenReturn("registration-ticket");

    OAuthAuthenticationOutcome result = service.authenticate(
      OAuthProvider.GOOGLE,
      "google-subject",
      "Ada@example.com",
      true,
      "Ada",
      "Okeke"
    );

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).saveAndFlush(userCaptor.capture());
    User created = userCaptor.getValue();
    assertThat(result.registrationPending()).isTrue();
    assertThat(result.registrationCode()).isEqualTo("registration-ticket");
    assertThat(created.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
    assertThat(created.isPasswordLoginEnabled()).isFalse();
    assertThat(created.getMatricNumber()).isNull();
    assertThat(created.getRoles()).extracting(role -> role.getName()).containsExactly(RoleName.STUDENT);
    verify(oauthAccountRepository).saveAndFlush(any(OAuthAccount.class));
    verify(handoffService, never()).issue(any(User.class));
  }

  @Test
  void newVerifiedAppleIdentityCreatesPendingStudent() {
    User savedUser = new User("Grace", "Hopper", null, "grace@privaterelay.appleid.com", "random-hash");
    when(systemSettingService.isStudentRegistrationEnabled()).thenReturn(true);
    when(userRepository.existsByEmail("grace@privaterelay.appleid.com")).thenReturn(false);
    when(roleRepository.findByName(RoleName.STUDENT))
      .thenReturn(Optional.of(TestUsers.roleWithPermission(RoleName.STUDENT, PermissionName.STUDENT_VIEW)));
    when(passwordService.encode(anyString())).thenReturn("random-hash");
    when(userRepository.saveAndFlush(any(User.class))).thenReturn(savedUser);
    when(registrationTicketService.issue(savedUser)).thenReturn("apple-registration-ticket");

    OAuthAuthenticationOutcome result = service.authenticate(
      OAuthProvider.APPLE,
      "apple-subject",
      "Grace@PrivateRelay.AppleID.com",
      true,
      "Grace",
      "Hopper"
    );

    assertThat(result.registrationPending()).isTrue();
    assertThat(result.registrationCode()).isEqualTo("apple-registration-ticket");
    verify(oauthAccountRepository).saveAndFlush(any(OAuthAccount.class));
  }

  @Test
  void existingLinkedIdentityUsesOneTimeLoginHandoff() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(verificationDocumentRepository.existsByUserId(student.getId())).thenReturn(true);
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.APPLE, "apple-subject"))
      .thenReturn(Optional.of(new OAuthAccount(student, OAuthProvider.APPLE, "apple-subject", null)));
    when(handoffService.issue(student)).thenReturn("handoff-code");

    OAuthAuthenticationOutcome result = service.authenticate(
      OAuthProvider.APPLE,
      "apple-subject",
      null,
      false,
      null,
      null
    );

    assertThat(result.registrationPending()).isFalse();
    assertThat(result.handoffCode()).isEqualTo("handoff-code");
    verify(handoffService).issue(student);
    verify(userRepository, never()).saveAndFlush(any(User.class));
  }

  @Test
  void existingLinkedGoogleIdentityUsesOneTimeLoginHandoff() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(verificationDocumentRepository.existsByUserId(student.getId())).thenReturn(true);
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.GOOGLE, "google-subject"))
      .thenReturn(Optional.of(new OAuthAccount(student, OAuthProvider.GOOGLE, "google-subject", null)));
    when(handoffService.issue(student)).thenReturn("google-handoff");

    OAuthAuthenticationOutcome result = service.authenticate(
      OAuthProvider.GOOGLE,
      "google-subject",
      null,
      false,
      null,
      null
    );

    assertThat(result.handoffCode()).isEqualTo("google-handoff");
    assertThat(result.registrationPending()).isFalse();
  }

  @Test
  void activeStudentWithMissingVerificationDocumentCannotUseOAuthLogin() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.GOOGLE, "subject"))
      .thenReturn(Optional.of(new OAuthAccount(student, OAuthProvider.GOOGLE, "subject", null)));

    assertThatThrownBy(() -> service.authenticate(
      OAuthProvider.GOOGLE,
      "subject",
      null,
      false,
      null,
      null
    )).isInstanceOf(DisabledException.class)
      .hasMessage("Student verification must be completed before account access.");
    verify(handoffService, never()).issue(any(User.class));
  }

  @Test
  void existingLinkedPendingStudentRemainsPending() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.GOOGLE, "subject"))
      .thenReturn(Optional.of(new OAuthAccount(student, OAuthProvider.GOOGLE, "subject", "ada@example.com")));

    OAuthAuthenticationOutcome result = service.authenticate(
      OAuthProvider.GOOGLE,
      "subject",
      "ada@example.com",
      true,
      "Ada",
      "Okeke"
    );

    assertThat(result.registrationPending()).isTrue();
    assertThat(result.registrationCode()).isNull();
    verify(handoffService, never()).issue(any(User.class));
  }

  @Test
  void existingLinkedIdentityCannotAuthenticateRejectedOrSuspendedAccount() {
    User rejected = TestUsers.student(AccountStatus.REJECTED, "hash");
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.GOOGLE, "rejected"))
      .thenReturn(Optional.of(new OAuthAccount(rejected, OAuthProvider.GOOGLE, "rejected", null)));
    assertThatThrownBy(() -> service.authenticate(
      OAuthProvider.GOOGLE, "rejected", null, false, null, null
    )).isInstanceOf(DisabledException.class);

    User suspended = TestUsers.student(AccountStatus.SUSPENDED, "hash");
    when(oauthAccountRepository.findByProviderAndProviderSubjectId(OAuthProvider.APPLE, "suspended"))
      .thenReturn(Optional.of(new OAuthAccount(suspended, OAuthProvider.APPLE, "suspended", null)));
    assertThatThrownBy(() -> service.authenticate(
      OAuthProvider.APPLE, "suspended", null, false, null, null
    )).isInstanceOf(LockedException.class);
  }

  @Test
  void emailCollisionDoesNotCreateOrLinkAnAccount() {
    when(systemSettingService.isStudentRegistrationEnabled()).thenReturn(true);
    when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

    assertThatThrownBy(() -> service.authenticate(
      OAuthProvider.GOOGLE,
      "new-provider-subject",
      "existing@example.com",
      true,
      "Existing",
      "Student"
    )).isInstanceOf(DuplicateResourceException.class);

    verify(userRepository, never()).saveAndFlush(any(User.class));
    verify(oauthAccountRepository, never()).saveAndFlush(any(OAuthAccount.class));
  }

  @Test
  void registrationDisabledByAdministratorIsRespected() {
    when(systemSettingService.isStudentRegistrationEnabled()).thenReturn(false);

    assertThatThrownBy(() -> service.authenticate(
      OAuthProvider.GOOGLE,
      "new-subject",
      "new@example.com",
      true,
      "New",
      "Student"
    )).isInstanceOf(BusinessRuleException.class);

    verify(userRepository, never()).saveAndFlush(any(User.class));
  }

  @Test
  void providerCannotBeLinkedToAnotherAccountsEmail() {
    User target = TestUsers.student(AccountStatus.ACTIVE, "target-hash");
    User emailOwner = TestUsers.admin(AccountStatus.ACTIVE, "owner-hash", false);
    when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
    when(oauthAccountRepository.findByIdentityForUpdate(OAuthProvider.GOOGLE, "other-subject"))
      .thenReturn(Optional.empty());
    when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(emailOwner));

    assertThatThrownBy(() -> service.link(
      target.getId(),
      OAuthProvider.GOOGLE,
      "other-subject",
      "owner@example.com",
      true
    )).isInstanceOf(ConflictException.class);

    verify(oauthAccountRepository, never()).saveAndFlush(any(OAuthAccount.class));
  }

  @Test
  void authenticatedUserCanExplicitlyLinkUnclaimedProviderIdentity() {
    User target = TestUsers.student(AccountStatus.ACTIVE, "target-hash");
    when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
    when(oauthAccountRepository.findByIdentityForUpdate(OAuthProvider.GOOGLE, "google-subject"))
      .thenReturn(Optional.empty());
    when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(target));

    service.link(
      target.getId(),
      OAuthProvider.GOOGLE,
      "google-subject",
      "ada@example.com",
      true
    );

    verify(oauthAccountRepository).saveAndFlush(any(OAuthAccount.class));
  }

  @Test
  void providerAlreadyLinkedToAnotherUserCannotBeLinked() {
    User target = TestUsers.student(AccountStatus.ACTIVE, "target-hash");
    User owner = TestUsers.admin(AccountStatus.ACTIVE, "owner-hash", false);
    when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
    when(oauthAccountRepository.findByIdentityForUpdate(OAuthProvider.APPLE, "claimed-subject"))
      .thenReturn(Optional.of(new OAuthAccount(owner, OAuthProvider.APPLE, "claimed-subject", null)));

    assertThatThrownBy(() -> service.link(
      target.getId(),
      OAuthProvider.APPLE,
      "claimed-subject",
      null,
      false
    )).isInstanceOf(ConflictException.class);
    verify(oauthAccountRepository, never()).saveAndFlush(any(OAuthAccount.class));
  }

  @Test
  void oauthOnlyAccountCannotUnlinkItsOnlyProvider() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    student.setPasswordLoginEnabled(false);
    when(userRepository.findById(student.getId())).thenReturn(Optional.of(student));
    when(oauthAccountRepository.countByUserId(student.getId())).thenReturn(1L);

    assertThatThrownBy(() -> service.unlink(student.getId(), OAuthProvider.GOOGLE))
      .isInstanceOf(ConflictException.class);

    verify(oauthAccountRepository, never()).deleteByProviderAndUserId(any(), any());
  }

  @Test
  void passwordEnabledUserCanUnlinkProvider() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(userRepository.findById(student.getId())).thenReturn(Optional.of(student));
    when(oauthAccountRepository.countByUserId(student.getId())).thenReturn(1L);
    when(oauthAccountRepository.findAllByUserId(student.getId())).thenReturn(
      java.util.List.of(new OAuthAccount(student, OAuthProvider.GOOGLE, "subject", null))
    );

    service.unlink(student.getId(), OAuthProvider.GOOGLE);

    verify(oauthAccountRepository).deleteByProviderAndUserId(OAuthProvider.GOOGLE, student.getId());
  }

  @Test
  void linkedProviderListIsNormalizedAndSorted() {
    UUID userId = UUID.randomUUID();
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(oauthAccountRepository.findAllByUserId(userId)).thenReturn(java.util.List.of(
      new OAuthAccount(student, OAuthProvider.GOOGLE, "google-subject", "a@example.com"),
      new OAuthAccount(student, OAuthProvider.APPLE, "apple-subject", "a@example.com")
    ));

    assertThat(service.linkedProviders(userId)).containsExactly("apple", "google");
  }
}
