package com.ellectronic.voting.contestant.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationRequest;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.dto.ContestantAssignedPositionResponse;
import com.ellectronic.voting.contestant.dto.ContestantDashboardResponse;
import com.ellectronic.voting.contestant.dto.ContestantElectionSummaryResponse;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.dashboard.dto.StudentProfileSummary;
import com.ellectronic.voting.dashboard.event.DashboardCacheChangedEvent;
import com.ellectronic.voting.election.dto.ElectionSummaryResponse;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.system.service.SystemSettingService;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ContestantSelfService {

  private final ContestantApplicationRepository contestantApplicationRepository;
  private final ElectionCategoryRepository electionCategoryRepository;
  private final ElectionPositionCandidateRepository candidateRepository;
  private final ElectionResultRepository electionResultRepository;
  private final ElectionResultService electionResultService;
  private final UserRepository userRepository;
  private final CurrentUserService currentUserService;
  private final Clock clock;
  private final ApplicationEventPublisher eventPublisher;
  private final SystemSettingService systemSettingService;

  public ContestantSelfService(
    ContestantApplicationRepository contestantApplicationRepository,
    ElectionCategoryRepository electionCategoryRepository,
    ElectionPositionCandidateRepository candidateRepository,
    ElectionResultRepository electionResultRepository,
    ElectionResultService electionResultService,
    UserRepository userRepository,
    CurrentUserService currentUserService,
    Clock clock,
    ApplicationEventPublisher eventPublisher
  ) {
    this(
      contestantApplicationRepository,
      electionCategoryRepository,
      candidateRepository,
      electionResultRepository,
      electionResultService,
      userRepository,
      currentUserService,
      clock,
      eventPublisher,
      null
    );
  }

  @Autowired
  public ContestantSelfService(
    ContestantApplicationRepository contestantApplicationRepository,
    ElectionCategoryRepository electionCategoryRepository,
    ElectionPositionCandidateRepository candidateRepository,
    ElectionResultRepository electionResultRepository,
    ElectionResultService electionResultService,
    UserRepository userRepository,
    CurrentUserService currentUserService,
    Clock clock,
    ApplicationEventPublisher eventPublisher,
    SystemSettingService systemSettingService
  ) {
    this.contestantApplicationRepository = contestantApplicationRepository;
    this.electionCategoryRepository = electionCategoryRepository;
    this.candidateRepository = candidateRepository;
    this.electionResultRepository = electionResultRepository;
    this.electionResultService = electionResultService;
    this.userRepository = userRepository;
    this.currentUserService = currentUserService;
    this.clock = clock;
    this.eventPublisher = eventPublisher;
    this.systemSettingService = systemSettingService;
  }

  @Transactional
  public ContestantApplicationResponse apply(ContestantApplicationRequest request) {
    User authenticated = currentUserService.requireAuthenticatedUser();
    User student = userRepository.findByIdForUpdate(authenticated.getId())
      .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found."));

    assertEligibleStudentApplicant(student);

    if (systemSettingService != null && !systemSettingService.isContestantApplicationsEnabled()) {
      throw new BusinessRuleException("Contestant applications are currently disabled by the administrator.");
    }

    contestantApplicationRepository.findByUserId(student.getId()).ifPresent(existing -> {
      if (existing.getStatus() == ContestantApplicationStatus.PENDING) {
        throw new ConflictException("You already have a pending contestant application.");
      }
      if (existing.getStatus() == ContestantApplicationStatus.APPROVED) {
        throw new ConflictException("Your contestant application has already been approved.");
      }
      throw new ConflictException("You have already submitted a contestant application.");
    });

    ElectionCategory category = electionCategoryRepository.findById(request.electionCategoryId())
      .orElseThrow(() -> new ResourceNotFoundException("Election category was not found."));

    ContestantApplication application = new ContestantApplication(
      student,
      category,
      LocalDateTime.now(clock)
    );

    try {
      ContestantApplication saved = contestantApplicationRepository.saveAndFlush(application);
      if (eventPublisher != null) {
        eventPublisher.publishEvent(new DashboardCacheChangedEvent(student.getId(), false));
      }
      return ContestantApplicationResponse.from(saved);
    } catch (DataIntegrityViolationException exception) {
      throw new ConflictException("A contestant application already exists for this account.");
    }
  }

  @Transactional(readOnly = true)
  public ContestantApplicationResponse myApplication() {
    User student = currentUserService.requireAuthenticatedUser();
    assertEligibleStudentApplicant(student);

    ContestantApplication application = contestantApplicationRepository.findByUserId(student.getId())
      .orElseThrow(() -> new ResourceNotFoundException("You have not submitted a contestant application."));

    return ContestantApplicationResponse.from(application);
  }

  @Transactional(readOnly = true)
  public ContestantDashboardResponse dashboard() {
    User contestantUser = currentUserService.requireAuthenticatedUser();

    if (contestantUser.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new AccessDeniedException("Only active accounts can access the contestant dashboard.");
    }
    if (!contestantUser.hasRole(RoleName.CONTESTANT)) {
      throw new AccessDeniedException("Only approved contestants can access the contestant dashboard.");
    }

    ContestantApplication application = contestantApplicationRepository.findByUserId(contestantUser.getId())
      .filter(app -> app.getStatus() == ContestantApplicationStatus.APPROVED)
      .orElseThrow(() -> new AccessDeniedException("Only approved contestants can access the contestant dashboard."));

    List<ElectionPositionCandidate> assignments = candidateRepository.findAllByContestantId(application.getId());

    Map<UUID, Election> electionsById = new LinkedHashMap<>();
    Map<UUID, List<ContestantAssignedPositionResponse>> positionsByElectionId = new LinkedHashMap<>();

    for (ElectionPositionCandidate assignment : assignments) {
      Election election = assignment.getElectionPosition().getElection();
      if (election.getStatus() == ElectionStatus.DRAFT) {
        continue;
      }
      electionsById.putIfAbsent(election.getId(), election);
      positionsByElectionId
        .computeIfAbsent(election.getId(), ignored -> new ArrayList<>())
        .add(ContestantAssignedPositionResponse.from(assignment));
    }

    List<Election> sortedElections = electionsById.values().stream()
      .sorted(Comparator.comparing(Election::getStartDate, Comparator.nullsLast(Comparator.reverseOrder()))
        .thenComparing(Election::getTitle, String.CASE_INSENSITIVE_ORDER))
      .toList();

    Set<UUID> publishedElectionIds = sortedElections.isEmpty()
      ? Set.of()
      : electionResultRepository.findElectionIdsByElectionIdInAndResultStatus(
        sortedElections.stream().map(Election::getId).toList(),
        ElectionResultStatus.PUBLISHED
      );

    List<ContestantElectionSummaryResponse> assignedElections = new ArrayList<>();
    List<ElectionResultResponse> publishedResults = new ArrayList<>();

    for (Election election : sortedElections) {
      List<ContestantAssignedPositionResponse> positions = positionsByElectionId
        .getOrDefault(election.getId(), List.of())
        .stream()
        .sorted(Comparator.comparing(ContestantAssignedPositionResponse::positionName, String.CASE_INSENSITIVE_ORDER))
        .toList();

      boolean isPublished = publishedElectionIds.contains(election.getId());
      assignedElections.add(new ContestantElectionSummaryResponse(
        ElectionSummaryResponse.from(election),
        positions,
        isPublished
      ));

      if (isPublished) {
        publishedResults.add(electionResultService.published(election.getId()));
      }
    }

    StudentProfileSummary profile = new StudentProfileSummary(
      contestantUser.getId(),
      contestantUser.getFirstName(),
      contestantUser.getLastName(),
      contestantUser.getMatricNumber(),
      contestantUser.getAccountStatus()
    );

    return new ContestantDashboardResponse(
      profile,
      ContestantApplicationResponse.from(application),
      assignedElections,
      publishedResults
    );
  }

  private void assertEligibleStudentApplicant(User user) {
    if (!user.hasRole(RoleName.STUDENT) || user.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
      throw new AccessDeniedException("Only student accounts can perform contestant application operations.");
    }
    if (user.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new BusinessRuleException("Only active student accounts can submit or view a contestant application.");
    }
  }
}
