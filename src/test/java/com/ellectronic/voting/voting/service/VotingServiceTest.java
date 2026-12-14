package com.ellectronic.voting.voting.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.dto.VoteSelectionRequest;
import com.ellectronic.voting.voting.dto.VoteSubmissionRequest;
import com.ellectronic.voting.voting.repository.BallotSelectionRepository;
import com.ellectronic.voting.voting.repository.ElectionBallotRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VotingServiceTest {

  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionPositionRepository positionRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private ContestantApplicationRepository contestantRepository;
  @Mock private ElectionParticipationRepository participationRepository;
  @Mock private ElectionBallotRepository ballotRepository;
  @Mock private BallotSelectionRepository selectionRepository;
  @Mock private CurrentUserService currentUserService;

  private VotingService service;
  private User student;
  private User administrator;
  private Clock clock;
  private Election election;
  private ElectionPosition position;
  private ContestantApplication contestant;

  @BeforeEach
  void setUp() {
    clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);
    student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionCategory category = new ElectionCategory("STUDENT COUNCIL", administrator);
    election = new Election(
      "Annual Election",
      null,
      now.minusHours(1),
      now.plusHours(1),
      administrator,
      Set.of(category),
      now
    );
    election.open(administrator, now);
    position = new ElectionPosition(election, "President", "president", null, administrator, now);
    contestant = new ContestantApplication(student, category);
    contestant.approve(administrator);
    TestUsers.assignField(election, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    TestUsers.assignField(position, "id", UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
    TestUsers.assignField(contestant, "id", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
    service = new VotingService(
      electionRepository,
      positionRepository,
      candidateRepository,
      contestantRepository,
      participationRepository,
      ballotRepository,
      selectionRepository,
      currentUserService,
      clock
    );
  }

  @Test
  void rejectsInactiveStudent() {
    User inactive = TestUsers.student(AccountStatus.SUSPENDED, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(inactive);

    assertThatThrownBy(() -> service.status(UUID.randomUUID()))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("ACTIVE");
  }

  @Test
  void rejectsRepeatVoting() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
    when(electionRepository.findByIdForUpdate(anyElectionId())).thenReturn(Optional.of(election));
    when(participationRepository.existsByElectionIdAndVoterId(
      election.getId(),
      student.getId()
    )).thenReturn(true);

    assertThatThrownBy(() -> service.submit(
      election.getId(),
      new VoteSubmissionRequest(List.of())
    ))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("already");
  }

  @Test
  void rejectsDuplicatePositionSelections() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
    when(electionRepository.findByIdForUpdate(election.getId())).thenReturn(Optional.of(election));
    when(participationRepository.existsByElectionIdAndVoterId(
      election.getId(),
      student.getId()
    )).thenReturn(false);
    when(positionRepository.findByIdAndElectionId(position.getId(), election.getId()))
      .thenReturn(Optional.of(position));
    when(contestantRepository.findById(contestant.getId())).thenReturn(Optional.of(contestant));
    when(candidateRepository.existsByElectionPositionIdAndContestantId(
      position.getId(),
      contestant.getId()
    )).thenReturn(true);

    VoteSubmissionRequest request = new VoteSubmissionRequest(List.of(
      new VoteSelectionRequest(position.getId(), contestant.getId()),
      new VoteSelectionRequest(position.getId(), contestant.getId())
    ));

    assertThatThrownBy(() -> service.submit(election.getId(), request))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("Duplicate");
  }

  private UUID anyElectionId() {
    return election.getId();
  }
}
