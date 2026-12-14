package com.ellectronic.voting.election.repository;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.election.entity.ElectionCategory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class ElectionCategoryRepositoryTest {

  @Autowired
  private ElectionCategoryRepository electionCategoryRepository;

  @Autowired
  private UserRepository userRepository;

  @Test
  void generatesUuidTimestampsAndCreator() {
    User administrator = persistAdministrator();
    ElectionCategory saved = electionCategoryRepository.saveAndFlush(
      new ElectionCategory("GOVERNORSHIP", administrator)
    );

    assertThat(saved.getId()).isNotNull();
    assertThat(saved.getCreatedAt()).isNotNull();
    assertThat(saved.getUpdatedAt()).isNotNull();
    assertThat(saved.getCreatedBy().getId()).isEqualTo(administrator.getId());
  }

  @Test
  void enforcesUniqueCategoryName() {
    User administrator = persistAdministrator();
    electionCategoryRepository.saveAndFlush(new ElectionCategory("PRESIDENTIAL", administrator));

    assertThatThrownBy(() ->
      electionCategoryRepository.saveAndFlush(new ElectionCategory("PRESIDENTIAL", administrator))
    ).isInstanceOf(DataIntegrityViolationException.class);
  }

  private User persistAdministrator() {
    User administrator = new User("Ada", "Admin", null, "category.admin@example.com", "hash");
    administrator.setAccountStatus(AccountStatus.ACTIVE);
    return userRepository.saveAndFlush(administrator);
  }
}
