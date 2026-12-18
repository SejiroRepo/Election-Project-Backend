package com.ellectronic.voting.voting.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.entity.ElectionResult;
import com.ellectronic.voting.voting.repository.BallotSelectionRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectionResultServiceTest {

  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionPositionRepository positionRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private BallotSelectionRepository selectionRepository;
  @Mock private ElectionParticipationRepository participationRepository;
  @Mock private ElectionResultRepository resultRepository;
  @Mock private UserRepository userRepository;
  @Mock private CurrentUserService currentUserService;
  @Mock private AdminAuditService adminAuditService;

  private ElectionResultService service;
  private Election election;
  private ElectionPosition position;
  private ContestantApplication first;
  private ContestantApplication second;
  private User administrator;

  @BeforeEach
  void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionCategory category = new ElectionCategory("STUDENT COUNCIL", administrator);
    election = new Election(
      "Annual Election",
      null,
      now.minusHours(2),
      now.minusHours(1),
      administrator,
      Set.of(category),
      now.minusHours(3)
    );
    election.close(administrator, now);
    position = new ElectionPosition(election, "President", "president", null, administrator, now);

    User firstUser = TestUsers.student(AccountStatus.ACTIVE, "hash");
    TestUsers.assignField(firstUser, "firstName", "Ada");
    TestUsers.assignField(firstUser, "lastName", "Lovelace");
    first = new ContestantApplication(firstUser, category);
    first.approve(administrator);

    User secondUser = TestUsers.student(AccountStatus.ACTIVE, "hash");
    TestUsers.assignField(secondUser, "firstName", "Grace");
    TestUsers.assignField(secondUser, "lastName", "Hopper");
    second = new ContestantApplication(secondUser, category);
    second.approve(administrator);

    TestUsers.assignField(election, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    TestUsers.assignField(position, "id", UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
    TestUsers.assignField(first, "id", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
    TestUsers.assignField(second, "id", UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"));

    service = new ElectionResultService(
      electionRepository,
      positionRepository,
      candidateRepository,
      selectionRepository,
      participationRepository,
      resultRepository,
      userRepository,
      currentUserService,
      adminAuditService,
      clock
    );
  }

  @Test
  void identifiesTieAndIncludesZeroVoteCandidate() {
    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(positionRepository.findAllByElectionId(election.getId())).thenReturn(List.of(position));
    when(candidateRepository.findAllByElectionPositionElectionId(election.getId()))
      .thenReturn(List.of(
        new ElectionPositionCandidate(position, first, election.getCreatedBy(), LocalDateTime.now()),
        new ElectionPositionCandidate(position, second, election.getCreatedBy(), LocalDateTime.now())
      ));
    when(selectionRepository.countVotesByElection(election.getId()))
      .thenReturn(List.of(
        projection(position.getId(), first.getId(), 3),
        projection(position.getId(), second.getId(), 3)
      ));
    when(resultRepository.findByElectionId(election.getId())).thenReturn(Optional.empty());

    ElectionResultResponse response = service.calculated(election.getId());

    assertThat(response.positions()).hasSize(1);
    assertThat(response.positions().get(0).isTie()).isTrue();
    assertThat(response.positions().get(0).hasWinner()).isFalse();
    assertThat(response.positions().get(0).winner()).isNull();
    assertThat(response.positions().get(0).totalVotes()).isEqualTo(6);
  }

  @Test
  void positionWithNoVotesHasNoWinner() {
    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(positionRepository.findAllByElectionId(election.getId())).thenReturn(List.of(position));
    when(candidateRepository.findAllByElectionPositionElectionId(election.getId()))
      .thenReturn(List.of(
        new ElectionPositionCandidate(position, first, election.getCreatedBy(), LocalDateTime.now())
      ));
    when(selectionRepository.countVotesByElection(election.getId())).thenReturn(List.of());
    when(resultRepository.findByElectionId(election.getId())).thenReturn(Optional.empty());

    ElectionResultResponse response = service.calculated(election.getId());

    assertThat(response.positions().get(0).totalVotes()).isZero();
    assertThat(response.positions().get(0).hasWinner()).isFalse();
    assertThat(response.positions().get(0).candidates()).hasSize(1);
    assertThat(response.positions().get(0).candidates().get(0).votes()).isZero();
  }

  @Test
  void publishRequiresVerifiedResult() {
    when(electionRepository.findByIdForUpdate(election.getId())).thenReturn(Optional.of(election));
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(resultRepository.findByElectionId(election.getId()))
      .thenReturn(Optional.of(new ElectionResult(election)));

    assertThatThrownBy(() -> service.publish(election.getId()))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("verified");
  }

  private BallotSelectionRepository.VoteCountProjection projection(
    UUID positionId,
    UUID contestantId,
    long voteCount
  ) {
    return new BallotSelectionRepository.VoteCountProjection() {
      @Override public UUID getPositionId() { return positionId; }
      @Override public UUID getContestantId() { return contestantId; }
      @Override public long getVoteCount() { return voteCount; }
    };
  }
}
