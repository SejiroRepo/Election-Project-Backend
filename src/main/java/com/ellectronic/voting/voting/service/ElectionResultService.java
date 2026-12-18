package com.ellectronic.voting.voting.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.voting.dto.ElectionCandidateResultResponse;
import com.ellectronic.voting.voting.dto.ElectionParticipationStatisticsResponse;
import com.ellectronic.voting.voting.dto.ElectionPositionResultResponse;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.entity.ElectionResult;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import com.ellectronic.voting.voting.repository.BallotSelectionRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.ElectionAnnouncementEvent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ElectionResultService {

  private final ElectionRepository electionRepository;
  private final ElectionPositionRepository positionRepository;
  private final ElectionPositionCandidateRepository candidateRepository;
  private final BallotSelectionRepository selectionRepository;
  private final ElectionParticipationRepository participationRepository;
  private final ElectionResultRepository resultRepository;
  private final UserRepository userRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final Clock clock;
  private final ApplicationEventPublisher eventPublisher;

  public ElectionResultService(
    ElectionRepository electionRepository,
    ElectionPositionRepository positionRepository,
    ElectionPositionCandidateRepository candidateRepository,
    BallotSelectionRepository selectionRepository,
    ElectionParticipationRepository participationRepository,
    ElectionResultRepository resultRepository,
    UserRepository userRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock
  ) {
    this.electionRepository = electionRepository;
    this.positionRepository = positionRepository;
    this.candidateRepository = candidateRepository;
    this.selectionRepository = selectionRepository;
    this.participationRepository = participationRepository;
    this.resultRepository = resultRepository;
    this.userRepository = userRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
    this.eventPublisher = null;
  }

  @Autowired
  public ElectionResultService(
    ElectionRepository electionRepository,
    ElectionPositionRepository positionRepository,
    ElectionPositionCandidateRepository candidateRepository,
    BallotSelectionRepository selectionRepository,
    ElectionParticipationRepository participationRepository,
    ElectionResultRepository resultRepository,
    UserRepository userRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock,
    ApplicationEventPublisher eventPublisher
  ) {
    this.electionRepository = electionRepository;
    this.positionRepository = positionRepository;
    this.candidateRepository = candidateRepository;
    this.selectionRepository = selectionRepository;
    this.participationRepository = participationRepository;
    this.resultRepository = resultRepository;
    this.userRepository = userRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
    this.eventPublisher = eventPublisher;
  }

  @Transactional(readOnly = true)
  public ElectionResultResponse calculated(UUID electionId) {
    Election election = requireElection(electionId);
    return calculate(election);
  }

  @Transactional
  public ElectionResultResponse verify(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    requireCompletedElection(election);

    User administrator = requireAdministrator();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionResult result = resultRepository.findByElectionId(electionId)
      .orElseGet(() -> resultRepository.saveAndFlush(new ElectionResult(election)));

    if (result.getResultStatus() == ElectionResultStatus.UNVERIFIED) {
      result.verify(administrator, now);
      resultRepository.save(result);
      adminAuditService.record(
        administrator,
        AuditAction.ELECTION_RESULT_VERIFY,
        AdminAuditService.ELECTION_RESULT,
        electionId,
        null
      );
    }
    return calculate(election);
  }

  @Transactional
  public ElectionResultResponse publish(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    requireCompletedElection(election);

    User administrator = requireAdministrator();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionResult result = resultRepository.findByElectionId(electionId)
      .orElseThrow(() -> new BusinessRuleException(
        "Election results must be verified before publication."
      ));

    if (result.getResultStatus() == ElectionResultStatus.PUBLISHED) {
      return calculate(election);
    }
    if (result.getResultStatus() != ElectionResultStatus.VERIFIED) {
      throw new BusinessRuleException("Election results must be verified before publication.");
    }

    result.publish(administrator, now);
    resultRepository.save(result);
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_RESULT_PUBLISH,
      AdminAuditService.ELECTION_RESULT,
      electionId,
      null
    );
    if (eventPublisher != null) {
      eventPublisher.publishEvent(new ElectionAnnouncementEvent(
        electionId,
        "Election results published",
        "Official results are now available for the election \"" + election.getTitle() + "\".",
        NotificationType.ELECTION_RESULTS_PUBLISHED,
        "ELECTION_RESULTS_PUBLISHED:" + electionId
      ));
    }
    return calculate(election);
  }

  @Transactional(readOnly = true)
  public ElectionResultResponse published(UUID electionId) {
    Election election = requireElection(electionId);
    ElectionResult result = resultRepository.findByElectionId(electionId)
      .orElseThrow(() -> new BusinessRuleException(
        "Election results have not been published."
      ));
    if (result.getResultStatus() != ElectionResultStatus.PUBLISHED) {
      throw new BusinessRuleException("Election results have not been published.");
    }
    return calculate(election);
  }

  @Transactional(readOnly = true)
  public ElectionParticipationStatisticsResponse participation(UUID electionId) {
    Election election = requireElection(electionId);
    long eligible = userRepository.countEligibleStudents();
    long participants = participationRepository.countEligibleParticipants(electionId);
    long nonParticipants = Math.max(0L, eligible - participants);
    BigDecimal percentage = eligible == 0
      ? BigDecimal.ZERO.setScale(2)
      : BigDecimal.valueOf(participants)
        .multiply(BigDecimal.valueOf(100))
        .divide(BigDecimal.valueOf(eligible), 2, RoundingMode.HALF_UP);

    return new ElectionParticipationStatisticsResponse(
      election.getId(),
      eligible,
      participants,
      nonParticipants,
      percentage
    );
  }

  private ElectionResultResponse calculate(Election election) {
    ElectionResult result = resultRepository.findByElectionId(election.getId()).orElse(null);
    Map<String, Long> counts = new HashMap<>();
    for (BallotSelectionRepository.VoteCountProjection projection
      : selectionRepository.countVotesByElection(election.getId())) {
      counts.put(
        projection.getPositionId() + ":" + projection.getContestantId(),
        projection.getVoteCount()
      );
    }

    Map<UUID, List<com.ellectronic.voting.election.entity.ElectionPositionCandidate>> assignments =
      new HashMap<>();
    for (var assignment
      : candidateRepository.findAllByElectionPositionElectionId(election.getId())) {
      assignments
        .computeIfAbsent(assignment.getElectionPosition().getId(), ignored -> new ArrayList<>())
        .add(assignment);
    }

    List<ElectionPositionResultResponse> positions = new ArrayList<>();
    for (ElectionPosition position
      : positionRepository.findAllByElectionId(election.getId())) {
      List<ElectionCandidateResultResponse> candidates = new ArrayList<>();
      long totalVotes = 0;

      for (var assignment : assignments.getOrDefault(position.getId(), List.of())) {
        ContestantApplication contestant = assignment.getContestant();
        long votes = counts.getOrDefault(
          position.getId() + ":" + contestant.getId(),
          0L
        );
        totalVotes += votes;
        candidates.add(new ElectionCandidateResultResponse(
          contestant.getId(),
          publicName(contestant),
          votes,
          percentage(votes, totalVotes),
          0
        ));
      }

      candidates.sort(Comparator
        .comparingLong(ElectionCandidateResultResponse::votes)
        .reversed()
        .thenComparing(ElectionCandidateResultResponse::candidateName, String.CASE_INSENSITIVE_ORDER));

      List<ElectionCandidateResultResponse> ranked = new ArrayList<>();
      int previousRank = 0;
      long previousVotes = -1;
      ElectionCandidateResultResponse winner = null;
      boolean isTie = false;

      for (int index = 0; index < candidates.size(); index++) {
        ElectionCandidateResultResponse candidate = candidates.get(index);
        int rank = candidate.votes() == previousVotes
          ? previousRank
          : index + 1;
        BigDecimal candidatePercentage = percentage(candidate.votes(), totalVotes);
        ElectionCandidateResultResponse rankedCandidate = new ElectionCandidateResultResponse(
          candidate.contestantId(),
          candidate.candidateName(),
          candidate.votes(),
          candidatePercentage,
          rank
        );
        ranked.add(rankedCandidate);
        previousRank = rank;
        previousVotes = candidate.votes();
      }

      if (!ranked.isEmpty() && ranked.get(0).votes() > 0) {
        long highest = ranked.get(0).votes();
        long winners = ranked.stream().filter(candidate -> candidate.votes() == highest).count();
        isTie = winners > 1;
        if (!isTie) {
          winner = ranked.get(0);
        }
      }

      positions.add(new ElectionPositionResultResponse(
        position.getId(),
        position.getName(),
        totalVotes,
        winner != null,
        isTie,
        winner,
        ranked
      ));
    }

    positions.sort(Comparator.comparing(ElectionPositionResultResponse::positionName,
      String.CASE_INSENSITIVE_ORDER));

    return new ElectionResultResponse(
      election.getId(),
      election.getTitle(),
      election.getStatus().name(),
      result == null ? ElectionResultStatus.UNVERIFIED : result.getResultStatus(),
      result == null ? null : result.getVerifiedAt(),
      result == null ? null : result.getPublishedAt(),
      positions
    );
  }

  private Election requireElection(UUID electionId) {
    return electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
  }

  private void requireCompletedElection(Election election) {
    if (election.getStatus() != ElectionStatus.COMPLETED) {
      throw new BusinessRuleException(
        "Election results can only be verified after the election is completed."
      );
    }
  }

  private User requireAdministrator() {
    User administrator = currentUserService.requireAuthenticatedUser();
    if (!administrator.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
      throw new BusinessRuleException("Only administrators may manage election results.");
    }
    return administrator;
  }

  private String publicName(ContestantApplication contestant) {
    if (contestant.getUser() == null) {
      return "Unknown Candidate";
    }
    String name = (contestant.getUser().getFirstName() + " "
      + contestant.getUser().getLastName()).trim();
    return name.isBlank() ? "Unknown Candidate" : name;
  }

  private BigDecimal percentage(long votes, long totalVotes) {
    if (totalVotes == 0) {
      return BigDecimal.ZERO.setScale(2);
    }
    return BigDecimal.valueOf(votes)
      .multiply(BigDecimal.valueOf(100))
      .divide(BigDecimal.valueOf(totalVotes), 2, RoundingMode.HALF_UP);
  }
}
