package com.ellectronic.voting.security.initializer;

import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.security.entity.Permission;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.PermissionRepository;
import com.ellectronic.voting.security.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityDataInitializerPermissionTest {

  @Mock
  private RoleRepository roleRepository;

  @Mock
  private PermissionRepository permissionRepository;

  @Test
  void seedsCategoryPermissionsForAdminStudentAndContestant() {
    when(permissionRepository.findByName(any())).thenAnswer(invocation -> {
      String name = invocation.getArgument(0);
      return Optional.of(new Permission(name, name));
    });
    when(roleRepository.findByName(any())).thenAnswer(invocation -> {
      RoleName roleName = invocation.getArgument(0);
      return Optional.of(new Role(roleName, roleName.name()));
    });
    ArgumentCaptor<Role> roleCaptor = ArgumentCaptor.forClass(Role.class);
    when(roleRepository.save(roleCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

    new SecurityDataInitializer(roleRepository, permissionRepository).run();

    Role admin = roleCaptor.getAllValues().stream()
      .filter(role -> role.getName() == RoleName.ADMIN)
      .findFirst()
      .orElseThrow();
    Role student = roleCaptor.getAllValues().stream()
      .filter(role -> role.getName() == RoleName.STUDENT)
      .findFirst()
      .orElseThrow();
    Role contestant = roleCaptor.getAllValues().stream()
      .filter(role -> role.getName() == RoleName.CONTESTANT)
      .findFirst()
      .orElseThrow();

    assertThat(admin.getPermissions()).extracting(Permission::getName)
      .contains(
        PermissionName.ELECTION_CATEGORY_CREATE.name(),
        PermissionName.ELECTION_CATEGORY_VIEW.name(),
        PermissionName.ELECTION_CREATE.name(),
        PermissionName.ELECTION_PUBLISH.name(),
        PermissionName.ELECTION_OPEN.name(),
        PermissionName.ELECTION_CLOSE.name(),
        PermissionName.ELECTION_CANCEL.name(),
        PermissionName.STUDENT_APPROVE.name(),
        PermissionName.CONTESTANT_APPROVE.name()
      );
    assertThat(student.getPermissions()).extracting(Permission::getName)
      .contains(PermissionName.ELECTION_CATEGORY_VIEW.name())
      .doesNotContain(PermissionName.ELECTION_CATEGORY_CREATE.name());
    assertThat(contestant.getPermissions()).extracting(Permission::getName)
      .contains(PermissionName.ELECTION_CATEGORY_VIEW.name());
  }
}
