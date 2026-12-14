package com.ellectronic.voting.voting.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.voting.dto.AvailableElectionResponse;
import com.ellectronic.voting.voting.dto.BallotCandidateResponse;
import com.ellectronic.voting.voting.dto.BallotPositionResponse;
import com.ellectronic.voting.voting.dto.ElectionBallotResponse;
import com.ellectronic.voting.voting.dto.VoteConfirmationResponse;
import com.ellectronic.voting.voting.dto.VoteSubmissionRequest;
import com.ellectronic.voting.voting.dto.VotingStatusResponse;
import com.ellectronic.voting.voting.entity.BallotSelection;
import com.ellectronic.voting.voting.entity.ElectionBallot;
import com.ellectronic.voting.voting.entity.ElectionParticipation;
import com.ellectronic.voting.voting.repository.BallotSelectionRepository;
import com.ellectronic.voting.voting.repository.ElectionBallotRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class VotingService {

  private final ElectionRepository electionRepository;
  private final ElectionPositionRepository positionRepository;
  private final ElectionPositionCandidateRepository candidateRepository;
  private final ContestantApplicationRepository contestantRepository;
  private final ElectionParticipationRepository participationRepository;
  private final ElectionBallotRepository ballotRepository;
  private final BallotSelectionRepository selectionRepository;
  private final CurrentUserService currentUserService;
  private final Clock clock;
  private final SecureRandom secureRandom = new SecureRandom();

  public VotingService(
    ElectionRepository electionRepository,
    ElectionPositionRepository positionRepository,
    ElectionPositionCandidateRepository candidateRepository,
    ContestantApplicationRepository contestantRepository,
    ElectionParticipationRepository participationRepository,
    ElectionBallotRepository ballotRepository,
    BallotSelectionRepository selectionRepository,
    CurrentUserService currentUserService,
    Clock clock
  ) {
    this.electionRepository = electionRepository;
    this.positionRepository = positionRepository;
    this.candidateRepository = candidateRepository;
    this.contestantRepository = contestantRepository;
    this.participationRepository = participationRepository;
    this.ballotRepository = ballotRepository;
    this.selectionRepository = selectionRepository;
    this.currentUserService = currentUserService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<AvailableElectionResponse> available() {
    User student = requireEligibleStudent();
    LocalDateTime now = LocalDateTime.now(clock);
    return electionRepository.findAvailableForVoting(now).stream()
      .map(election -> AvailableElectionResponse.from(
        election,
        participationRepository.existsByElectionIdAndVoterId(election.getId(), student.getId())
      ))
      .toList();
  }

  @Transactional(readOnly = true)
  public ElectionBallotResponse ballot(UUID electionId) {
    User student = requireEligibleStudent();
    Election election = requireElectionForRead(electionId);
    requireStudentNotAdmin(student);

    List<BallotPositionResponse> positions = positionRepository
      .findAllByElectionId(electionId)
      .stream()
      .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
      .map(position -> BallotPositionResponse.from(
        position,
        candidateRepository.findAllByElectionPositionId(position.getId()).stream()
          .map(ElectionPositionCandidate::getContestant)
          .filter(contestant -> contestant.getStatus() == ContestantApplicationStatus.APPROVED)
          .filter(contestant -> contestant.getUser() != null)
          .filter(contestant -> contestant.getUser().getAccountStatus() == AccountStatus.ACTIVE)
          .filter(contestant -> contestant.getElectionCategory() != null)
          .filter(contestant -> election.getCategories().contains(contestant.getElectionCategory()))
          .sorted((left, right) -> {
            String leftName = left.getUser().getFirstName() + " " + left.getUser().getLastName();
            String rightName = right.getUser().getFirstName() + " " + right.getUser().getLastName();
            return leftName.compareToIgnoreCase(rightName);
          })
          .map(BallotCandidateResponse::from)
          .toList()
      ))
      .toList();

    boolean hasParticipated = participationRepository
      .existsByElectionIdAndVoterId(electionId, student.getId());
    return ElectionBallotResponse.from(election, hasParticipated, positions);
  }

  @Transactional
  public VoteConfirmationResponse submit(UUID electionId, VoteSubmissionRequest request) {
    User student = requireEligibleStudent();
    requireStudentNotAdmin(student);

    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    LocalDateTime now = LocalDateTime.now(clock);
    requireOpenElection(election, now);

    if (participationRepository.existsByElectionIdAndVoterId(electionId, student.getId())) {
      throw new ConflictException("You have already submitted a vote for this election.");
    }
    if (request == null || request.selections() == null) {
      throw new BusinessRuleException("Selections are required.");
    }

    Set<UUID> positionIds = new HashSet<>();
    for (var selection : request.selections()) {
      if (selection == null
        || selection.positionId() == null
        || selection.contestantId() == null) {
        throw new BusinessRuleException("Each selection must include a position ID and contestant ID.");
      }
      if (!positionIds.add(selection.positionId())) {
        throw new ConflictException("Duplicate position selections are not allowed.");
      }

      ElectionPosition position = positionRepository
        .findByIdAndElectionId(selection.positionId(), electionId)
        .orElseThrow(() -> new ResourceNotFoundException(
          "Election position was not found for this election."
        ));

      ContestantApplication contestant = contestantRepository.findById(selection.contestantId())
        .orElseThrow(() -> new ResourceNotFoundException("Contestant application was not found."));
      if (contestant.getStatus() != ContestantApplicationStatus.APPROVED) {
        throw new BusinessRuleException("Only approved contestants may receive votes.");
      }
      if (contestant.getUser() == null
        || contestant.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
        throw new BusinessRuleException("The contestant's student account must be ACTIVE.");
      }
      if (contestant.getElectionCategory() == null
        || !election.getCategories().contains(contestant.getElectionCategory())) {
        throw new BusinessRuleException("The contestant is not eligible for this election.");
      }
      if (!candidateRepository.existsByElectionPositionIdAndContestantId(
        position.getId(),
        contestant.getId()
      )) {
        throw new BusinessRuleException(
          "The contestant is not assigned to the selected position."
        );
      }
    }

    ElectionBallot ballot = ballotRepository.saveAndFlush(new ElectionBallot(
      election,
      randomReference("BAL"),
      now
    ));

    for (var selection : request.selections()) {
      ElectionPosition position = positionRepository.findByIdAndElectionId(
        selection.positionId(),
        electionId
      ).orElseThrow();
      ContestantApplication contestant = contestantRepository.findById(selection.contestantId())
        .orElseThrow();
      selectionRepository.save(new BallotSelection(ballot, position, contestant));
    }

    String confirmationReference = randomReference("VOTE");
    try {
      ElectionParticipation participation = participationRepository.saveAndFlush(
        new ElectionParticipation(election, student, now, confirmationReference)
      );
      return new VoteConfirmationResponse(
        electionId,
        participation.getConfirmationReference(),
        participation.getParticipatedAt(),
        "Your vote has been successfully recorded."
      );
    } catch (DataIntegrityViolationException exception) {
      throw new ConflictException("You have already submitted a vote for this election.");
    }
  }

  @Transactional(readOnly = true)
  public VotingStatusResponse status(UUID electionId) {
    User student = requireEligibleStudent();
    Election election = electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    ElectionParticipation participation = participationRepository
      .findByElectionIdAndVoterId(election.getId(), student.getId())
      .orElse(null);

    return new VotingStatusResponse(
      election.getId(),
      participation != null,
      participation == null ? null : participation.getParticipatedAt(),
      participation == null
        ? "You have not participated in this election."
        : "You have successfully participated in this election."
    );
  }

  @Transactional(readOnly = true)
  public VoteConfirmationResponse confirmation(UUID electionId) {
    User student = requireEligibleStudent();
    Election election = electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    ElectionParticipation participation = participationRepository
      .findByElectionIdAndVoterId(election.getId(), student.getId())
      .orElseThrow(() -> new ResourceNotFoundException(
        "Voting confirmation was not found for this election."
      ));

    return new VoteConfirmationResponse(
      election.getId(),
      participation.getConfirmationReference(),
      participation.getParticipatedAt(),
      "Your vote has been successfully recorded."
    );
  }

  private User requireEligibleStudent() {
    User user = currentUserService.requireAuthenticatedUser();
    if (!user.hasRole(RoleName.STUDENT)) {
      throw new BusinessRuleException("Only students may access student voting operations.");
    }
    if (user.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new BusinessRuleException("Your student account must be ACTIVE.");
    }
    return user;
  }

  private void requireStudentNotAdmin(User student) {
    if (student.hasRole(RoleName.ADMIN) || student.hasRole(RoleName.SUPER_ADMIN)) {
      throw new BusinessRuleException("Administrators cannot cast student votes.");
    }
  }

  private Election requireElectionForRead(UUID electionId) {
    Election election = electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
    LocalDateTime now = LocalDateTime.now(clock);
    if (election.getStatus() != ElectionStatus.ONGOING) {
      throw new BusinessRuleException("The election is not currently available for voting.");
    }
    if (now.isBefore(election.getStartDate()) || now.isAfter(election.getEndDate())) {
      throw new BusinessRuleException("The election voting period is not currently open.");
    }
    return election;
  }

  private void requireOpenElection(Election election, LocalDateTime now) {
    if (election.getStatus() != ElectionStatus.ONGOING) {
      throw new BusinessRuleException("The election is not currently ongoing.");
    }
    if (now.isBefore(election.getStartDate()) || now.isAfter(election.getEndDate())) {
      throw new BusinessRuleException("The election voting period is not currently open.");
    }
  }

  private String randomReference(String prefix) {
    byte[] bytes = new byte[24];
    secureRandom.nextBytes(bytes);
    return prefix + "-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
