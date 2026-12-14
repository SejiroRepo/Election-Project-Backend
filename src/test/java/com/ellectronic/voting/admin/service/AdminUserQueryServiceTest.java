package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AdminUserDetailResponse;
import com.ellectronic.voting.admin.dto.AdminUserSummaryResponse;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.student.entity.StudentVerificationDocument;
import com.ellectronic.voting.student.repository.StudentVerificationDocumentRepository;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserQueryServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private StudentVerificationDocumentRepository documentRepository;

  @Mock
  private ContestantApplicationRepository contestantApplicationRepository;

  private AdminUserQueryService service;

  @BeforeEach
  void setUp() {
    service = new AdminUserQueryService(userRepository, documentRepository, contestantApplicationRepository);
  }

  @Test
  void mapsStudentListingWithoutSensitiveFields() {
    User student = TestUsers.student(AccountStatus.PENDING, "super-secret-hash");
    student.addRole(TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW));
    when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
      .thenReturn(new PageImpl<>(List.of(student)));

    PageResponse<AdminUserSummaryResponse> response = service.listStudents(
      AccountStatus.PENDING,
      0,
      10,
      "createdAt",
      "DESC"
    );

    assertThat(response.content()).hasSize(1);
    assertThat(response.content().getFirst().roles()).contains("STUDENT", "CONTESTANT");
    assertThat(response.content().getFirst().email()).isEqualTo("ada@example.com");
  }

  @Test
  void returnsStudentProfileWithVerificationAndContestantDetails() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    StudentVerificationDocument document = new StudentVerificationDocument(
      student,
      "CLOUDINARY",
      "private/storage-key",
      "image/jpeg",
      1024
    );
    TestUsers.assignField(document, "id", UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"));
    ElectionCategory category = new ElectionCategory("GOVERNORSHIP", TestUsers.admin(AccountStatus.ACTIVE, "hash", false));
    ContestantApplication application = new ContestantApplication(student, category);
    TestUsers.assignField(application, "id", UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"));

    when(userRepository.findById(student.getId())).thenReturn(Optional.of(student));
    when(documentRepository.findByUserId(student.getId())).thenReturn(Optional.of(document));
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.of(application));

    AdminUserDetailResponse response = service.getStudent(student.getId());

    assertThat(response.verificationDocument().documentId()).isEqualTo(document.getId());
    assertThat(response.verificationDocument().contentType()).isEqualTo("image/jpeg");
    assertThat(response.contestantApplication().id()).isEqualTo(application.getId());
    assertThat(response.contestantApplication().electionCategory().name()).isEqualTo("GOVERNORSHIP");
  }

  @Test
  void returnsNullContestantBlockWhenNoApplicationExists() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(userRepository.findById(student.getId())).thenReturn(Optional.of(student));
    when(documentRepository.findByUserId(student.getId())).thenReturn(Optional.empty());
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.empty());

    AdminUserDetailResponse response = service.getStudent(student.getId());

    assertThat(response.contestantApplication()).isNull();
    assertThat(response.verificationDocument()).isNull();
  }

  @Test
  void returnsNotFoundForUnknownUser() {
    UUID missingId = UUID.randomUUID();
    when(userRepository.findById(missingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getStudent(missingId))
      .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void hidesAdministratorAccountsFromStudentDetail() {
    User admin = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

    assertThatThrownBy(() -> service.getStudent(admin.getId()))
      .isInstanceOf(ResourceNotFoundException.class);
  }
}
