package com.ellectronic.voting.admin.controller;

import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.election.controller.AdminElectionCategoryController;
import com.ellectronic.voting.election.controller.ElectionCategoryController;
import com.ellectronic.voting.election.dto.CreateElectionCategoryRequest;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdminManagementAuthorizationTest {

  @Test
  void categoryCreateRequiresAdminPermission() throws Exception {
    Method method = AdminElectionCategoryController.class.getMethod("create", CreateElectionCategoryRequest.class);
    assertThat(method.getAnnotation(PreAuthorize.class).value())
      .isEqualTo(AdminAuthorizations.ELECTION_CATEGORY_CREATE);
  }

  @Test
  void categoryListRequiresViewPermission() throws Exception {
    Method method = ElectionCategoryController.class.getMethod("list");
    assertThat(method.getAnnotation(PreAuthorize.class).value())
      .isEqualTo(AdminAuthorizations.ELECTION_CATEGORY_VIEW);
  }

  @Test
  void studentReviewEndpointsRequireMatchingPermissions() throws Exception {
    Method approve = AdminUserController.class.getMethod("approve", UUID.class);
    Method reject = AdminUserController.class.getMethod("reject", UUID.class, ReviewDecisionRequest.class);
    Method list = AdminUserController.class.getMethod(
      "list",
      AccountStatus.class,
      Integer.class,
      Integer.class,
      String.class,
      String.class
    );
    Method get = AdminUserController.class.getMethod("get", UUID.class);

    assertThat(approve.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.STUDENT_APPROVE);
    assertThat(reject.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.STUDENT_REJECT);
    assertThat(list.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.STUDENT_VIEW);
    assertThat(get.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.STUDENT_VIEW);
  }

  @Test
  void contestantReviewEndpointsRequireMatchingPermissions() throws Exception {
    Method approve = AdminContestantController.class.getMethod("approve", UUID.class);
    Method reject = AdminContestantController.class.getMethod("reject", UUID.class, ReviewDecisionRequest.class);

    assertThat(approve.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.CONTESTANT_APPROVE);
    assertThat(reject.getAnnotation(PreAuthorize.class).value()).isEqualTo(AdminAuthorizations.CONTESTANT_REJECT);
  }
}
