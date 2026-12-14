package com.ellectronic.voting.contestant.service;

import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class ContestantReviewServiceTest {

  @Mock
  private ContestantApplicationRepository contestantApplicationRepository;

  @Mock
  private RoleRepository roleRepository;

  @Mock
  private CurrentUserService currentUserService;

  @Mock
  private AdminAuditService adminAuditService;

  private ContestantReviewService service;
  private User administrator;
  private Role contestantRole;

  @BeforeEach
  void setUp() {
    service = new ContestantReviewService(
      contestantApplicationRepository,
      roleRepository,
      currentUserService,
      adminAuditService
    );
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    contestantRole = TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW);
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
  }

  @Test
  void approvesPendingApplicationForActiveStudent() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    ContestantApplication application = pendingApplication(student);
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));
    when(roleRepository.findByName(RoleName.CONTESTANT)).thenReturn(Optional.of(contestantRole));
    when(contestantApplicationRepository.save(application)).thenReturn(application);

    ContestantApplicationResponse response = service.approve(application.getId());

    assertThat(application.getStatus()).isEqualTo(ContestantApplicationStatus.APPROVED);
    assertThat(application.getReviewedBy()).isEqualTo(administrator);
    assertThat(application.getReviewedAt()).isNotNull();
    assertThat(student.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(student.hasRole(RoleName.CONTESTANT)).isTrue();
    assertThat(student.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(response.status()).isEqualTo(ContestantApplicationStatus.APPROVED);
    verify(adminAuditService).record(
      eq(administrator),
      eq(AuditAction.CONTESTANT_APPROVE),
      eq(AdminAuditService.CONTESTANT_APPLICATION),
      eq(application.getId()),
      eq(null)
    );
  }

  @Test
  void doesNotDuplicateContestantRole() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    student.addRole(contestantRole);
    ContestantApplication application = pendingApplication(student);
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));
    when(contestantApplicationRepository.save(application)).thenReturn(application);

    service.approve(application.getId());

    assertThat(student.getRoles()).filteredOn(role -> role.getName() == RoleName.CONTESTANT).hasSize(1);
    verify(roleRepository, never()).findByName(RoleName.CONTESTANT);
  }

  @Test
  void rejectsApprovalWhenStudentIsPending() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    ContestantApplication application = pendingApplication(student);
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));

    assertThatThrownBy(() -> service.approve(application.getId()))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("ACTIVE");
    assertThat(student.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
    assertThat(student.hasRole(RoleName.CONTESTANT)).isFalse();
  }

  @Test
  void rejectsApprovalWhenStudentIsRejectedOrSuspended() {
    User rejected = TestUsers.student(AccountStatus.REJECTED, "hash");
    ContestantApplication rejectedApplication = pendingApplication(rejected);
    when(contestantApplicationRepository.findByIdForUpdate(rejectedApplication.getId()))
      .thenReturn(Optional.of(rejectedApplication));

    assertThatThrownBy(() -> service.approve(rejectedApplication.getId()))
      .isInstanceOf(BusinessRuleException.class);

    User suspended = TestUsers.student(AccountStatus.SUSPENDED, "hash");
    ContestantApplication suspendedApplication = pendingApplication(suspended);
    TestUsers.assignField(suspendedApplication, "id", UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
    when(contestantApplicationRepository.findByIdForUpdate(suspendedApplication.getId()))
      .thenReturn(Optional.of(suspendedApplication));

    assertThatThrownBy(() -> service.approve(suspendedApplication.getId()))
      .isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void rejectsAlreadyReviewedApplication() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    ContestantApplication application = pendingApplication(student);
    application.approve(administrator);
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));

    assertThatThrownBy(() -> service.approve(application.getId()))
      .isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsPendingApplicationWithoutChangingStudentAccount() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    ContestantApplication application = pendingApplication(student);
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));
    when(contestantApplicationRepository.save(application)).thenReturn(application);

    ContestantApplicationResponse response = service.reject(
      application.getId(),
      new ReviewDecisionRequest("Incomplete manifesto")
    );

    assertThat(response.status()).isEqualTo(ContestantApplicationStatus.REJECTED);
    assertThat(student.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(student.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(student.hasRole(RoleName.CONTESTANT)).isFalse();
    verify(contestantApplicationRepository).save(application);
    verify(adminAuditService).record(
      eq(administrator),
      eq(AuditAction.CONTESTANT_REJECT),
      eq(AdminAuditService.CONTESTANT_APPLICATION),
      eq(application.getId()),
      eq("Incomplete manifesto")
    );
  }

  @Test
  void rejectsRepeatedRejection() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    ContestantApplication application = pendingApplication(student);
    application.reject(administrator, "No");
    when(contestantApplicationRepository.findByIdForUpdate(application.getId())).thenReturn(Optional.of(application));

    assertThatThrownBy(() -> service.reject(application.getId(), null))
      .isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsUnknownApplication() {
    UUID missingId = UUID.randomUUID();
    when(contestantApplicationRepository.findByIdForUpdate(missingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.approve(missingId))
      .isInstanceOf(ResourceNotFoundException.class);
  }

  private ContestantApplication pendingApplication(User student) {
    ElectionCategory category = new ElectionCategory("GOVERNORSHIP", administrator);
    TestUsers.assignField(category, "id", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
    ContestantApplication application = new ContestantApplication(student, category);
    TestUsers.assignField(application, "id", UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"));
    TestUsers.assignField(application, "version", 0L);
    return application;
  }
}
