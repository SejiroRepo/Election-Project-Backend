package com.ellectronic.voting.admin.support;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

class AdminPageRequestsTest {

  @Test
  void appliesDefaultsAndCapsPageSize() {
    Pageable pageable = AdminPageRequests.of(null, 500, "passwordHash", "ASC");

    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(50);
    assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.ASC);
  }

  @Test
  void allowsApprovedSortFields() {
    Pageable pageable = AdminPageRequests.of(1, 10, "lastName", "ASC");

    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(10);
    assertThat(pageable.getSort().getOrderFor("lastName").getDirection()).isEqualTo(Sort.Direction.ASC);
  }
}
