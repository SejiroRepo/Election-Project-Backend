package com.ellectronic.voting.admin.repository;

import com.ellectronic.voting.admin.support.UserSpecifications;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.security.entity.Permission;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.PermissionRepository;
import com.ellectronic.voting.security.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryStudentListingTest {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private RoleRepository roleRepository;

  @Autowired
  private PermissionRepository permissionRepository;

  private Role studentRole;
  private Role contestantRole;
  private Role adminRole;

  @BeforeEach
  void setUp() {
    studentRole = persistRole(RoleName.STUDENT, PermissionName.STUDENT_VIEW);
    contestantRole = persistRole(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW);
    adminRole = persistRole(RoleName.ADMIN, PermissionName.ADMIN_VIEW);
  }

  @Test
  void filtersStudentsByStatusAndExcludesAdministrators() {
    persistStudent("Ada", "PENDING", "ada.pending@example.com", AccountStatus.PENDING, false);
    persistStudent("Bola", "ACTIVE", "bola.active@example.com", AccountStatus.ACTIVE, true);
    persistStudent("Chi", "REJECTED", "chi.rejected@example.com", AccountStatus.REJECTED, false);
    persistStudent("Dele", "SUSPENDED", "dele.suspended@example.com", AccountStatus.SUSPENDED, false);
    persistAdministrator();

    Page<User> pending = userRepository.findAll(
      UserSpecifications.registeredStudents(AccountStatus.PENDING),
      PageRequest.of(0, 10, Sort.by("firstName"))
    );
    Page<User> all = userRepository.findAll(
      UserSpecifications.registeredStudents(null),
      PageRequest.of(0, 10, Sort.by("firstName"))
    );
    Page<User> firstPage = userRepository.findAll(
      UserSpecifications.registeredStudents(null),
      PageRequest.of(0, 2, Sort.by("firstName"))
    );

    assertThat(pending.getContent()).extracting(User::getFirstName).containsExactly("Ada");
    assertThat(all.getTotalElements()).isEqualTo(4);
    assertThat(all.getContent()).extracting(User::getEmail).doesNotContain("admin.list@example.com");
    assertThat(all.getContent().stream().filter(user -> "Bola".equals(user.getFirstName())).count()).isEqualTo(1);
    assertThat(firstPage.getContent()).hasSize(2);
    assertThat(firstPage.getTotalElements()).isEqualTo(4);
  }

  @Test
  void searchesStudentsByMatriculationNameAndStatus() {
    persistStudent("Ada", "PENDING", "ada.pending@example.com", AccountStatus.PENDING, false);
    persistStudent("Ada", "ACTIVE", "ada.active@example.com", AccountStatus.ACTIVE, true);
    persistStudent("John", "2024/001", "john@example.com", AccountStatus.ACTIVE, false);
    persistStudent("Mary", "2024/002", "mary@example.com", AccountStatus.ACTIVE, false);

    Page<User> firstName = userRepository.findAll(
      UserSpecifications.registeredStudents(null, "ada"),
      PageRequest.of(0, 10)
    );
    Page<User> fullName = userRepository.findAll(
      UserSpecifications.registeredStudents(AccountStatus.ACTIVE, "john student"),
      PageRequest.of(0, 10)
    );
    Page<User> matriculation = userRepository.findAll(
      UserSpecifications.registeredStudents(AccountStatus.ACTIVE, "2024/00"),
      PageRequest.of(0, 10)
    );

    assertThat(firstName.getContent()).extracting(User::getFirstName).containsExactlyInAnyOrder("Ada", "Ada");
    assertThat(fullName.getContent()).extracting(User::getFirstName).containsExactly("John");
    assertThat(matriculation.getContent()).extracting(User::getFirstName).containsExactlyInAnyOrder("John", "Mary");
  }

  private void persistStudent(
    String firstName,
    String matricSuffix,
    String email,
    AccountStatus status,
    boolean alsoContestant
  ) {
    User user = new User(firstName, "Student", "STU/" + matricSuffix, email, "hashed-password");
    user.setAccountStatus(status);
    user.addRole(studentRole);
    if (alsoContestant) {
      user.addRole(contestantRole);
    }
    userRepository.saveAndFlush(user);
  }

  private void persistAdministrator() {
    User admin = new User("Admin", "User", null, "admin.list@example.com", "hashed-password");
    admin.setAccountStatus(AccountStatus.ACTIVE);
    admin.addRole(adminRole);
    userRepository.saveAndFlush(admin);
  }

  private Role persistRole(RoleName roleName, PermissionName permissionName) {
    Permission permission = permissionRepository.save(new Permission(permissionName.name(), permissionName.name()));
    Role role = new Role(roleName, roleName.name());
    role.addPermission(permission);
    return roleRepository.save(role);
  }
}
