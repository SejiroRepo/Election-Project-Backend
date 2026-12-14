package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AccountReviewResponse;
import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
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
class StudentAccountReviewServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private CurrentUserService currentUserService;

  @Mock
  private AdminAuditService adminAuditService;

  private StudentAccountReviewService service;
  private User administrator;

  @BeforeEach
  void setUp() {
    service = new StudentAccountReviewService(userRepository, currentUserService, adminAuditService);
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
  }

  @Test
  void approvesPendingStudent() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(userRepository.save(student)).thenReturn(student);

    AccountReviewResponse response = service.approve(student.getId());

    assertThat(student.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(response.accountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(response.reviewedBy().id()).isEqualTo(administrator.getId());
    verify(adminAuditService).record(
      eq(administrator),
      eq(AuditAction.STUDENT_APPROVE),
      eq(AdminAuditService.USER),
      eq(student.getId()),
      eq(null)
    );
  }

  @Test
  void rejectsUnknownUser() {
    UUID missingId = UUID.randomUUID();
    when(userRepository.findByIdForUpdate(missingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.approve(missingId))
      .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void rejectsApprovalOfActiveStudent() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));

    assertThatThrownBy(() -> service.approve(student.getId()))
      .isInstanceOf(ConflictException.class);
    verify(userRepository, never()).save(any());
  }

  @Test
  void rejectsApprovalOfRejectedStudent() {
    User student = TestUsers.student(AccountStatus.REJECTED, "hash");
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));

    assertThatThrownBy(() -> service.approve(student.getId()))
      .isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsApprovalOfAdministrator() {
    User adminTarget = TestUsers.admin(AccountStatus.PENDING, "hash", false);
    when(userRepository.findByIdForUpdate(adminTarget.getId())).thenReturn(Optional.of(adminTarget));

    assertThatThrownBy(() -> service.approve(adminTarget.getId()))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("Administrator");
  }

  @Test
  void rejectsApprovalWithoutStudentRole() {
    User contestantOnly = new User("No", "Student", "STU/9999", "nostudent@example.com", "hash");
    contestantOnly.setAccountStatus(AccountStatus.PENDING);
    contestantOnly.addRole(TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW));
    TestUsers.assignId(contestantOnly, UUID.fromString("44444444-4444-4444-4444-444444444444"));
    when(userRepository.findByIdForUpdate(contestantOnly.getId())).thenReturn(Optional.of(contestantOnly));

    assertThatThrownBy(() -> service.approve(contestantOnly.getId()))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("student");
  }

  @Test
  void rejectsPendingStudentAndPreservesAccount() {
    User student = TestUsers.student(AccountStatus.PENDING, "hash");
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(userRepository.save(student)).thenReturn(student);

    AccountReviewResponse response = service.reject(student.getId(), new ReviewDecisionRequest("Unreadable ID"));

    assertThat(student.getAccountStatus()).isEqualTo(AccountStatus.REJECTED);
    assertThat(response.userId()).isEqualTo(student.getId());
    verify(userRepository).save(student);
    verify(adminAuditService).record(
      eq(administrator),
      eq(AuditAction.STUDENT_REJECT),
      eq(AdminAuditService.USER),
      eq(student.getId()),
      eq("Unreadable ID")
    );
  }

  @Test
  void rejectsRejectionOfActiveAccount() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));

    assertThatThrownBy(() -> service.reject(student.getId(), null))
      .isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsRejectionOfUnknownUser() {
    UUID missingId = UUID.randomUUID();
    when(userRepository.findByIdForUpdate(missingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.reject(missingId, null))
      .isInstanceOf(ResourceNotFoundException.class);
  }
}
