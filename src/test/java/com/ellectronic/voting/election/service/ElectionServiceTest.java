package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.election.dto.CreateElectionRequest;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectionServiceTest {

  @Mock
  private ElectionRepository electionRepository;
  @Mock
  private ElectionCategoryRepository electionCategoryRepository;
  @Mock
  private CurrentUserService currentUserService;
  @Mock
  private AdminAuditService adminAuditService;

  private ElectionService service;
  private Clock clock;
  private User administrator;

  @BeforeEach
  void setUp() {
    clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    service = new ElectionService(
      electionRepository,
      electionCategoryRepository,
      currentUserService,
      adminAuditService,
      clock
    );
  }

  @Test
  void rejectsEndDateBeforeStartDate() {
    LocalDateTime start = LocalDateTime.now(clock);
    assertThatThrownBy(() -> service.create(new CreateElectionRequest(
      "Student Council",
      "Annual election",
      start,
      start.minusHours(1),
      Set.of(UUID.randomUUID())
    ))).isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void rejectsMissingCategories() {
    LocalDateTime now = LocalDateTime.now(clock);
    assertThatThrownBy(() -> service.create(new CreateElectionRequest(
      "Student Council",
      null,
      now.plusDays(1),
      now.plusDays(2),
      Set.of()
    ))).isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void publishesValidDraftElection() {
    UUID electionId = UUID.randomUUID();
    UUID categoryId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionCategory category = new ElectionCategory("PRESIDENT", administrator);
    Election election = new Election(
      "Student Council",
      "Annual election",
      now.plusDays(1),
      now.plusDays(2),
      administrator,
      Set.of(category),
      now
    );

    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(electionRepository.save(election)).thenReturn(election);

    assertThat(service.publish(electionId).status()).isEqualTo(ElectionStatus.PUBLISHED);
  }

  @Test
  void rejectsOpeningBeforeStartDate() {
    UUID electionId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionCategory category = new ElectionCategory("PRESIDENT", administrator);
    Election election = new Election(
      "Student Council",
      null,
      now.plusDays(1),
      now.plusDays(2),
      administrator,
      Set.of(category),
      now
    );
    election.publish(administrator, now);

    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));

    assertThatThrownBy(() -> service.open(electionId))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("before");
  }

  @Test
  void rejectsClosingNonOngoingElection() {
    UUID electionId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    Election election = new Election(
      "Student Council",
      null,
      now.plusDays(1),
      now.plusDays(2),
      administrator,
      Set.of(new ElectionCategory("PRESIDENT", administrator)),
      now
    );

    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));

    assertThatThrownBy(() -> service.close(electionId))
      .isInstanceOf(ConflictException.class);
  }
}
