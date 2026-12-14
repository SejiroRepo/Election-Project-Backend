package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.dto.AssignElectionCandidateRequest;
import com.ellectronic.voting.election.dto.CreateElectionPositionRequest;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectionPositionServiceTest {

  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionPositionRepository positionRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private ContestantApplicationRepository contestantRepository;
  @Mock private CurrentUserService currentUserService;
  @Mock private AdminAuditService adminAuditService;

  private ElectionPositionService service;
  private User administrator;
  private Clock clock;

  @BeforeEach
  void setUp() {
    clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    service = new ElectionPositionService(
      electionRepository,
      positionRepository,
      candidateRepository,
      contestantRepository,
      currentUserService,
      adminAuditService,
      clock
    );
  }

  @Test
  void rejectsMutatingPositionAfterElectionStarts() {
    UUID electionId = UUID.randomUUID();
    UUID positionId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    Election election = election(now);
    election.open(administrator, now);
    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));

    assertThatThrownBy(() -> service.delete(electionId, positionId))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("Only draft or published");
  }

  @Test
  void rejectsDuplicateNormalizedPositionName() {
    UUID electionId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    Election election = election(now);
    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));
    when(positionRepository.existsByElectionIdAndNormalizedName(electionId, "vice president"))
      .thenReturn(true);

    assertThatThrownBy(() -> service.create(
      electionId,
      new CreateElectionPositionRequest("  Vice   President ", null)
    ))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("already exists");
  }

  @Test
  void assignsApprovedEligibleContestant() {
    UUID electionId = UUID.randomUUID();
    UUID positionId = UUID.randomUUID();
    UUID contestantId = UUID.randomUUID();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionCategory category = new ElectionCategory("STUDENT COUNCIL", administrator);
    Election election = new Election(
      "Annual Election",
      null,
      now.plusDays(1),
      now.plusDays(2),
      administrator,
      Set.of(category),
      now
    );
    election.publish(administrator, now);

    ContestantApplication contestant = new ContestantApplication(
      TestUsers.student(AccountStatus.ACTIVE, "hash"),
      category
    );
    contestant.approve(administrator);

    when(electionRepository.findByIdForUpdate(electionId)).thenReturn(Optional.of(election));
    when(positionRepository.findByIdAndElectionIdForUpdate(positionId, electionId))
      .thenReturn(Optional.of(new com.ellectronic.voting.election.entity.ElectionPosition(
        election,
        "President",
        "president",
        null,
        administrator,
        now
      )));
    when(contestantRepository.findByIdForUpdate(contestantId))
      .thenReturn(Optional.of(contestant));
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(candidateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    assertThat(service.assign(
      electionId,
      positionId,
      new AssignElectionCandidateRequest(contestantId)
    ).electionCategoryName()).isEqualTo("STUDENT COUNCIL");
  }

  private Election election(LocalDateTime now) {
    ElectionCategory category = new ElectionCategory("STUDENT COUNCIL", administrator);
    return new Election(
      "Annual Election",
      null,
      now.plusDays(1),
      now.plusDays(2),
      administrator,
      Set.of(category),
      now
    );
  }
}
