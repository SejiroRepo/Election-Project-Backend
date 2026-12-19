package com.ellectronic.voting.contestant.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.PermissionName;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationRequest;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.dto.ContestantDashboardResponse;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.dashboard.event.DashboardCacheChangedEvent;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.dto.ElectionCandidateResultResponse;
import com.ellectronic.voting.voting.dto.ElectionPositionResultResponse;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContestantSelfServiceTest {

  @Mock private ContestantApplicationRepository contestantApplicationRepository;
  @Mock private ElectionCategoryRepository electionCategoryRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private ElectionResultRepository electionResultRepository;
  @Mock private ElectionResultService electionResultService;
  @Mock private UserRepository userRepository;
  @Mock private CurrentUserService currentUserService;
  @Mock private ApplicationEventPublisher eventPublisher;

  private Clock clock;
  private ContestantSelfService service;
  private User admin;
  private ElectionCategory category;

  @BeforeEach
  void setUp() {
    clock = Clock.fixed(Instant.parse("2026-12-19T10:00:00Z"), ZoneOffset.UTC);
    service = new ContestantSelfService(
      contestantApplicationRepository,
      electionCategoryRepository,
      candidateRepository,
      electionResultRepository,
      electionResultService,
      userRepository,
      currentUserService,
      clock,
      eventPublisher
    );
    admin = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    category = new ElectionCategory("PRESIDENTIAL", admin);
    TestUsers.assignField(category, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
  }

  @Test
  void activeStudentCanSubmitContestantApplicationWithoutGainingContestantRole() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.empty());
    when(electionCategoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
    when(contestantApplicationRepository.saveAndFlush(any(ContestantApplication.class))).thenAnswer(invocation -> {
      ContestantApplication saved = invocation.getArgument(0);
      TestUsers.assignField(saved, "id", UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
      return saved;
    });

    ContestantApplicationResponse response = service.apply(new ContestantApplicationRequest(category.getId()));

    assertThat(response.id()).isEqualTo(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
    assertThat(response.userId()).isEqualTo(student.getId());
    assertThat(response.status()).isEqualTo(ContestantApplicationStatus.PENDING);
    assertThat(response.electionCategory().id()).isEqualTo(category.getId());
    assertThat(response.submittedAt()).isEqualTo(LocalDateTime.now(clock));
    assertThat(student.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(student.hasRole(RoleName.CONTESTANT)).isFalse();
    verify(eventPublisher).publishEvent(new DashboardCacheChangedEvent(student.getId(), false));
  }

  @Test
  void nonActiveStudentsCannotSubmitApplication() {
    for (AccountStatus status : List.of(AccountStatus.PENDING, AccountStatus.SUSPENDED, AccountStatus.REJECTED)) {
      User student = TestUsers.student(status, "hash");
      when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
      when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));

      assertThatThrownBy(() -> service.apply(new ContestantApplicationRequest(category.getId())))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("active");
    }
    verify(contestantApplicationRepository, never()).saveAndFlush(any());
  }

  @Test
  void preventsDuplicateApplicationsForPendingApprovedAndRejectedLifecycleStates() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);
    when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));

    ContestantApplication pending = new ContestantApplication(student, category, LocalDateTime.now(clock));
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.of(pending));
    assertThatThrownBy(() -> service.apply(new ContestantApplicationRequest(category.getId())))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("pending");

    pending.approve(admin);
    assertThatThrownBy(() -> service.apply(new ContestantApplicationRequest(category.getId())))
      .isInstanceOf(ConflictException.class)
      .hasMessageContaining("approved");

    ContestantApplication rejected = new ContestantApplication(student, category, LocalDateTime.now(clock));
    rejected.reject(admin, "Not eligible");
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.of(rejected));
    assertThatThrownBy(() -> service.apply(new ContestantApplicationRequest(category.getId())))
      .isInstanceOf(ConflictException.class);
  }

  @Test
  void myApplicationReturnsOnlyAuthenticatedStudentsApplicationAndHandlesMissing() {
    User student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(student);

    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.myApplication())
      .isInstanceOf(ResourceNotFoundException.class);

    ContestantApplication application = new ContestantApplication(student, category, LocalDateTime.now(clock));
    TestUsers.assignField(application, "id", UUID.randomUUID());
    application.reject(admin, "Missing manifesto");
    when(contestantApplicationRepository.findByUserId(student.getId())).thenReturn(Optional.of(application));

    ContestantApplicationResponse response = service.myApplication();

    assertThat(response.userId()).isEqualTo(student.getId());
    assertThat(response.status()).isEqualTo(ContestantApplicationStatus.REJECTED);
    assertThat(response.rejectionReason()).isEqualTo("Missing manifesto");
    verify(contestantApplicationRepository, times(2)).findByUserId(student.getId());
  }

  @Test
  void dashboardRejectsPendingRejectedOrSuspendedUsers() {
    User pendingStudent = TestUsers.student(AccountStatus.ACTIVE, "hash");
    when(currentUserService.requireAuthenticatedUser()).thenReturn(pendingStudent);
    assertThatThrownBy(() -> service.dashboard())
      .isInstanceOf(AccessDeniedException.class);

    User studentWithContestantRoleButPendingApp = TestUsers.student(AccountStatus.ACTIVE, "hash");
    studentWithContestantRoleButPendingApp.addRole(
      TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW)
    );
    ContestantApplication pendingApp = new ContestantApplication(
      studentWithContestantRoleButPendingApp, category, LocalDateTime.now(clock)
    );
    when(currentUserService.requireAuthenticatedUser()).thenReturn(studentWithContestantRoleButPendingApp);
    when(contestantApplicationRepository.findByUserId(studentWithContestantRoleButPendingApp.getId()))
      .thenReturn(Optional.of(pendingApp));
    assertThatThrownBy(() -> service.dashboard())
      .isInstanceOf(AccessDeniedException.class);

    User suspendedContestant = TestUsers.student(AccountStatus.SUSPENDED, "hash");
    suspendedContestant.addRole(
      TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW)
    );
    when(currentUserService.requireAuthenticatedUser()).thenReturn(suspendedContestant);
    assertThatThrownBy(() -> service.dashboard())
      .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void approvedContestantDashboardReusesResultsServiceExcludesDraftsAndAvoidsNPlusOne() {
    User contestant = TestUsers.student(AccountStatus.ACTIVE, "hash");
    contestant.addRole(TestUsers.roleWithPermission(RoleName.CONTESTANT, PermissionName.CONTESTANT_VIEW));

    ContestantApplication application = new ContestantApplication(contestant, category, LocalDateTime.now(clock));
    TestUsers.assignField(application, "id", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
    application.approve(admin);

    LocalDateTime now = LocalDateTime.now(clock);
    Election draftElection = new Election("Draft Election", "Hidden", now.plusDays(1), now.plusDays(2), admin, Set.of(category), now);
    TestUsers.assignField(draftElection, "id", UUID.fromString("10000000-0000-0000-0000-000000000001"));

    Election completedElection = new Election("2026 Student Union", "Main", now.minusDays(2), now.minusDays(1), admin, Set.of(category), now.minusDays(5));
    TestUsers.assignField(completedElection, "id", UUID.fromString("20000000-0000-0000-0000-000000000002"));
    completedElection.close(admin, now.minusHours(2));

    Election ongoingElection = new Election("2026 Faculty Election", "Active", now.minusHours(1), now.plusHours(5), admin, Set.of(category), now.minusDays(2));
    TestUsers.assignField(ongoingElection, "id", UUID.fromString("30000000-0000-0000-0000-000000000003"));
    ongoingElection.open(admin, now.minusHours(1));

    ElectionPosition draftPos = new ElectionPosition(draftElection, "President", "president", "Draft pos", admin, now);
    TestUsers.assignField(draftPos, "id", UUID.randomUUID());
    ElectionPosition completedPos = new ElectionPosition(completedElection, "President", "president", "Lead", admin, now);
    TestUsers.assignField(completedPos, "id", UUID.randomUUID());
    ElectionPosition ongoingPos = new ElectionPosition(ongoingElection, "Secretary", "secretary", "Minutes", admin, now);
    TestUsers.assignField(ongoingPos, "id", UUID.randomUUID());

    List<ElectionPositionCandidate> assignments = List.of(
      new ElectionPositionCandidate(draftPos, application, admin, now),
      new ElectionPositionCandidate(completedPos, application, admin, now),
      new ElectionPositionCandidate(ongoingPos, application, admin, now)
    );

    ElectionResultResponse publishedResult = new ElectionResultResponse(
      completedElection.getId(),
      completedElection.getTitle(),
      completedElection.getStatus().name(),
      ElectionResultStatus.PUBLISHED,
      now.minusHours(1),
      now.minusMinutes(30),
      List.of(new ElectionPositionResultResponse(
        completedPos.getId(),
        completedPos.getName(),
        10L,
        true,
        false,
        new ElectionCandidateResultResponse(application.getId(), "Ada Okeke", 7L, new BigDecimal("70.00"), 1),
        List.of(new ElectionCandidateResultResponse(application.getId(), "Ada Okeke", 7L, new BigDecimal("70.00"), 1))
      ))
    );

    when(currentUserService.requireAuthenticatedUser()).thenReturn(contestant);
    when(contestantApplicationRepository.findByUserId(contestant.getId())).thenReturn(Optional.of(application));
    when(candidateRepository.findAllByContestantId(application.getId())).thenReturn(assignments);
    when(electionResultRepository.findElectionIdsByElectionIdInAndResultStatus(
      any(), eq(ElectionResultStatus.PUBLISHED)
    )).thenReturn(Set.of(completedElection.getId()));
    when(electionResultService.published(completedElection.getId())).thenReturn(publishedResult);

    ContestantDashboardResponse dashboard = service.dashboard();

    assertThat(dashboard.profile().id()).isEqualTo(contestant.getId());
    assertThat(dashboard.application().status()).isEqualTo(ContestantApplicationStatus.APPROVED);
    assertThat(dashboard.assignedElections()).hasSize(2);
    assertThat(dashboard.assignedElections())
      .extracting(item -> item.election().id())
      .doesNotContain(draftElection.getId())
      .containsExactly(ongoingElection.getId(), completedElection.getId());
    assertThat(dashboard.publishedResults()).containsExactly(publishedResult);

    verify(candidateRepository, times(1)).findAllByContestantId(application.getId());
    verify(electionResultRepository, times(1)).findElectionIdsByElectionIdInAndResultStatus(any(), eq(ElectionResultStatus.PUBLISHED));
    verify(electionResultService, times(1)).published(completedElection.getId());
    verify(electionResultService, never()).published(ongoingElection.getId());
  }
}
