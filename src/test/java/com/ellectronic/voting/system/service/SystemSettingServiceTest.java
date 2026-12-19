package com.ellectronic.voting.system.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.dto.StudentRegistrationRequest;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.auth.service.StudentRegistrationPersistenceService;
import com.ellectronic.voting.auth.service.StudentRegistrationService;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationRequest;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.contestant.service.ContestantSelfService;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.storage.service.FileStorageService;
import com.ellectronic.voting.system.dto.SystemSettingResponse;
import com.ellectronic.voting.system.dto.UpdateSystemSettingRequest;
import com.ellectronic.voting.system.entity.SystemSetting;
import com.ellectronic.voting.system.enums.SystemSettingKey;
import com.ellectronic.voting.system.repository.SystemSettingRepository;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.service.ElectionResultService;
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
import java.util.List;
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
class SystemSettingServiceTest {

  @Mock private SystemSettingRepository settingRepository;
  @Mock private CurrentUserService currentUserService;
  @Mock private AdminAuditService adminAuditService;
  @Mock private UserRepository userRepository;
  @Mock private FileStorageService fileStorageService;
  @Mock private StudentRegistrationPersistenceService registrationPersistenceService;
  @Mock private ContestantApplicationRepository contestantApplicationRepository;
  @Mock private ElectionCategoryRepository electionCategoryRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private ElectionResultRepository electionResultRepository;
  @Mock private ElectionResultService electionResultService;

  private Clock clock;
  private SystemSettingService service;
  private User superAdmin;

  @BeforeEach
  void setUp() {
    clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
    service = new SystemSettingService(settingRepository, currentUserService, adminAuditService, clock);
    superAdmin = TestUsers.superAdmin("hash");
  }

  @Test
  void listsAllPermittedSettingsAndNeverExposesSecrets() {
    when(settingRepository.findAllByOrderBySettingKeyAsc()).thenReturn(List.of(
      new SystemSetting("MAINTENANCE_MODE", "true", SystemSettingKey.MAINTENANCE_MODE.description(), superAdmin, LocalDateTime.now(clock)),
      new SystemSetting("JWT_SECRET", "should-never-appear", "injected", superAdmin, LocalDateTime.now(clock))
    ));

    List<SystemSettingResponse> responses = service.listAll();

    assertThat(responses).hasSize(SystemSettingKey.values().length);
    assertThat(responses).extracting(SystemSettingResponse::key)
      .containsExactlyInAnyOrder(
        "MAINTENANCE_MODE",
        "MAINTENANCE_MESSAGE",
        "STUDENT_REGISTRATION_ENABLED",
        "CONTESTANT_APPLICATIONS_ENABLED",
        "ELECTION_ANNOUNCEMENTS_ENABLED"
      )
      .doesNotContain("JWT_SECRET");
  }

  @Test
  void rejectsSecretAndUnsupportedKeysOnReadAndUpdate() {
    for (String secretKey : List.of("JWT_SECRET", "DB_PASSWORD", "SMTP_PASSWORD", "ADMIN_PASSWORD", "CLOUDINARY_API_SECRET")) {
      assertThatThrownBy(() -> service.getByKey(secretKey))
        .isInstanceOf(ResourceNotFoundException.class);
      assertThatThrownBy(() -> service.update(secretKey, new UpdateSystemSettingRequest("hacked")))
        .isInstanceOf(BusinessRuleException.class);
    }
    verify(settingRepository, never()).saveAndFlush(any());
  }

  @Test
  void validatesSettingValuesBeforePersistence() {
    assertThatThrownBy(() -> service.update("MAINTENANCE_MODE", new UpdateSystemSettingRequest("maybe")))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("true");

    assertThatThrownBy(() -> service.update("STUDENT_REGISTRATION_ENABLED", new UpdateSystemSettingRequest("1")))
      .isInstanceOf(BusinessRuleException.class);

    assertThatThrownBy(() -> service.update("MAINTENANCE_MESSAGE", new UpdateSystemSettingRequest("   ")))
      .isInstanceOf(BusinessRuleException.class);

    assertThatThrownBy(() -> service.update("MAINTENANCE_MESSAGE", new UpdateSystemSettingRequest("a".repeat(301))))
      .isInstanceOf(BusinessRuleException.class);

    verify(settingRepository, never()).saveAndFlush(any());
  }

  @Test
  void updatesPermittedSettingRecordsActorAndWritesAuditLog() {
    LocalDateTime now = LocalDateTime.now(clock);
    SystemSetting existing = new SystemSetting(
      "MAINTENANCE_MODE",
      "false",
      SystemSettingKey.MAINTENANCE_MODE.description(),
      null,
      now.minusHours(1)
    );
    TestUsers.assignField(existing, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));

    when(currentUserService.requireAuthenticatedUser()).thenReturn(superAdmin);
    when(settingRepository.findBySettingKeyForUpdate("MAINTENANCE_MODE")).thenReturn(Optional.of(existing));
    when(settingRepository.saveAndFlush(existing)).thenReturn(existing);

    SystemSettingResponse response = service.update("maintenance_mode", new UpdateSystemSettingRequest(" TRUE "));

    assertThat(response.key()).isEqualTo("MAINTENANCE_MODE");
    assertThat(response.value()).isEqualTo("true");
    assertThat(response.updatedBy().id()).isEqualTo(superAdmin.getId());
    verify(adminAuditService).record(
      eq(superAdmin),
      eq(AuditAction.SYSTEM_SETTING_UPDATE),
      eq("SYSTEM_SETTING"),
      eq(existing.getId()),
      eq(null),
      eq(AuditOutcome.SUCCESS),
      eq("key=MAINTENANCE_MODE, value=true")
    );
  }

  @Test
  void enforcesStudentRegistrationDisabledControlInRegistrationService() {
    SystemSetting disabled = new SystemSetting(
      "STUDENT_REGISTRATION_ENABLED", "false", "desc", superAdmin, LocalDateTime.now(clock)
    );
    when(settingRepository.findBySettingKey("STUDENT_REGISTRATION_ENABLED")).thenReturn(Optional.of(disabled));

    StudentRegistrationService registrationService = new StudentRegistrationService(
      userRepository,
      fileStorageService,
      registrationPersistenceService,
      null,
      service
    );

    StudentRegistrationRequest request = new StudentRegistrationRequest(
      "Ada", "Okeke", "STU/999", "ada999@example.com", "Password123!"
    );
    MockMultipartFile file = new MockMultipartFile("schoolIdImage", "id.png", "image/png", new byte[]{1, 2, 3});

    assertThatThrownBy(() -> registrationService.register(request, file))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("disabled");
    verify(fileStorageService, never()).upload(any(), any());
  }

  @Test
  void enforcesContestantApplicationsDisabledControlInContestantService() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    SystemSetting disabled = new SystemSetting(
      "CONTESTANT_APPLICATIONS_ENABLED", "false", "desc", superAdmin, LocalDateTime.now(clock)
    );
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(settingRepository.findBySettingKey("CONTESTANT_APPLICATIONS_ENABLED")).thenReturn(Optional.of(disabled));

    ContestantSelfService contestantSelfService = new ContestantSelfService(
      contestantApplicationRepository,
      electionCategoryRepository,
      candidateRepository,
      electionResultRepository,
      electionResultService,
      userRepository,
      currentUserService,
      clock,
      null,
      service
    );

    assertThatThrownBy(() -> contestantSelfService.apply(new ContestantApplicationRequest(UUID.randomUUID())))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("disabled");
    verify(contestantApplicationRepository, never()).saveAndFlush(any());
  }
}
