package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.student.entity.StudentVerificationDocument;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdminUserDetailResponseTest {

  @Test
  void serializedPayloadOmitsPasswordHashAndStorageKey() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "super-secret-hash");
    StudentVerificationDocument document = new StudentVerificationDocument(
      student,
      "CLOUDINARY",
      "secret-storage-key",
      "image/png",
      2048
    );
    TestUsers.assignField(document, "id", UUID.randomUUID());

    AdminUserDetailResponse response = AdminUserDetailResponse.from(student, document, null);
    String json = JsonMapper.builder().build().writeValueAsString(response);

    assertThat(json).doesNotContain("super-secret-hash");
    assertThat(json).doesNotContain("secret-storage-key");
    assertThat(json).doesNotContain("passwordHash");
    assertThat(json).doesNotContain("storageKey");
    assertThat(json).contains("image/png");
  }
}
