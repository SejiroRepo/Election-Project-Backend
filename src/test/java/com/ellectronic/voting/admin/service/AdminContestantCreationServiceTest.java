package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AdminContestantCreationRequest;
import com.ellectronic.voting.admin.dto.AdminContestantCreationResponse;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminContestantCreationServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private ElectionCategoryRepository electionCategoryRepository;
  @Mock private ContestantApplicationRepository contestantApplicationRepository;
  @Mock private RoleRepository roleRepository;
  @Mock private CurrentUserService currentUserService;

  private AdminContestantCreationService service;
  private User administrator;
  private Role contestantRole;
  private ElectionCategory category;

  @BeforeEach
  void setUp() {
    service = new AdminContestantCreationService(
      userRepository,
      electionCategoryRepository,
      contestantApplicationRepository,
      roleRepository,
      currentUserService
    );
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    contestantRole = TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW);
    category = new ElectionCategory("GOVERNORSHIP", administrator);
    TestUsers.assignField(category, "id", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
  }

  @Test
  void createsApprovedApplicationAndAssignsContestantRole() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.empty());
    when(electionCategoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
    when(roleRepository.findByName(RoleName.CONTESTANT)).thenReturn(Optional.of(contestantRole));
    when(contestantApplicationRepository.saveAndFlush(any(ContestantApplication.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));
    when(userRepository.saveAndFlush(student)).thenReturn(student);

    AdminContestantCreationResponse response = service.create(
      student.getId(),
      new AdminContestantCreationRequest(category.getId())
    );

    assertThat(student.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(student.hasRole(RoleName.CONTESTANT)).isTrue();
    assertThat(response.studentId()).isEqualTo(student.getId());
    assertThat(response.contestantRoleAssigned()).isTrue();
    assertThat(response.status().name()).isEqualTo("APPROVED");
  }

  @Test
  void rejectsInactiveAndDuplicateStudents() {
    User pending = TestUsers.student(AccountStatus.PENDING, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(userRepository.findByIdForUpdate(pending.getId())).thenReturn(Optional.of(pending));

    assertThatThrownBy(() -> service.create(
      pending.getId(),
      new AdminContestantCreationRequest(category.getId())
    )).isInstanceOf(BusinessRuleException.class);

    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    ContestantApplication existing = new ContestantApplication(student, category);
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(contestantApplicationRepository.findByUserId(student.getId()))
      .thenReturn(Optional.of(existing));

    assertThatThrownBy(() -> service.create(
      student.getId(),
      new AdminContestantCreationRequest(category.getId())
    )).isInstanceOf(ConflictException.class);
  }
}
