package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.dto.AssignElectionCandidateRequest;
import com.ellectronic.voting.election.dto.CreateElectionPositionRequest;
import com.ellectronic.voting.election.dto.ElectionCandidateResponse;
import com.ellectronic.voting.election.dto.ElectionPositionResponse;
import com.ellectronic.voting.election.dto.UpdateElectionPositionRequest;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.election.support.PositionNameNormalizer;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ElectionPositionService {

  private final ElectionRepository electionRepository;
  private final ElectionPositionRepository positionRepository;
  private final ElectionPositionCandidateRepository candidateRepository;
  private final ContestantApplicationRepository contestantRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final Clock clock;

  public ElectionPositionService(
    ElectionRepository electionRepository,
    ElectionPositionRepository positionRepository,
    ElectionPositionCandidateRepository candidateRepository,
    ContestantApplicationRepository contestantRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock
  ) {
    this.electionRepository = electionRepository;
    this.positionRepository = positionRepository;
    this.candidateRepository = candidateRepository;
    this.contestantRepository = contestantRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
  }

  @Transactional
  public ElectionPositionResponse create(UUID electionId, CreateElectionPositionRequest request) {
    Election election = requireElectionForUpdate(electionId);
    requireMutableElection(election, "positions cannot be created");

    String name = PositionNameNormalizer.displayName(request.name());
    String normalizedName = PositionNameNormalizer.normalize(name);
    if (normalizedName == null || normalizedName.isBlank()) {
      throw new BusinessRuleException("Position name is required.");
    }
    if (positionRepository.existsByElectionIdAndNormalizedName(electionId, normalizedName)) {
      throw new ConflictException("A position with this name already exists in the election.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);
    ElectionPosition position = positionRepository.save(new ElectionPosition(
      election,
      name,
      normalizedName,
      blankToNull(request.description()),
      administrator,
      now
    ));
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_POSITION_CREATE,
      "ELECTION_POSITION",
      position.getId(),
      null
    );
    return ElectionPositionResponse.from(position, 0);
  }

  @Transactional(readOnly = true)
  public List<ElectionPositionResponse> list(UUID electionId) {
    Election election = requireVisibleElection(electionId);
    return positionRepository.findAllByElectionId(election.getId()).stream()
      .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
      .map(position -> ElectionPositionResponse.from(
        position,
        candidateRepository.countByElectionPositionId(position.getId())
      ))
      .toList();
  }

  @Transactional(readOnly = true)
  public ElectionPositionResponse get(UUID electionId, UUID positionId) {
    requireVisibleElection(electionId);
    ElectionPosition position = positionRepository.findByIdAndElectionId(positionId, electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election position was not found."));
    return ElectionPositionResponse.from(
      position,
      candidateRepository.countByElectionPositionId(position.getId())
    );
  }

  @Transactional
  public ElectionPositionResponse update(
    UUID electionId,
    UUID positionId,
    UpdateElectionPositionRequest request
  ) {
    Election election = requireElectionForUpdate(electionId);
    requireMutableElection(election, "positions cannot be updated");
    ElectionPosition position = positionRepository.findByIdAndElectionIdForUpdate(positionId, electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election position was not found."));

    String name = position.getName();
    String normalizedName = position.getNormalizedName();
    if (request.name() != null) {
      if (request.name().isBlank()) {
        throw new BusinessRuleException("Position name is required.");
      }
      name = PositionNameNormalizer.displayName(request.name());
      normalizedName = PositionNameNormalizer.normalize(name);
      if (positionRepository.existsByElectionIdAndNormalizedNameAndIdNot(
        electionId,
        normalizedName,
        positionId
      )) {
        throw new ConflictException("A position with this name already exists in the election.");
      }
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);
    position.update(
      request.name() == null ? null : name,
      normalizedName,
      blankToNull(request.description()),
      administrator,
      now
    );
    ElectionPosition saved = positionRepository.save(position);
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_POSITION_UPDATE,
      "ELECTION_POSITION",
      saved.getId(),
      null
    );
    return ElectionPositionResponse.from(
      saved,
      candidateRepository.countByElectionPositionId(saved.getId())
    );
  }

  @Transactional
  public void delete(UUID electionId, UUID positionId) {
    Election election = requireElectionForUpdate(electionId);
    requireMutableElection(election, "positions cannot be deleted");
    ElectionPosition position = positionRepository.findByIdAndElectionIdForUpdate(positionId, electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election position was not found."));
    if (candidateRepository.countByElectionPositionId(positionId) > 0) {
      throw new ConflictException("Positions with assigned contestants cannot be deleted.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    positionRepository.delete(position);
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_POSITION_DELETE,
      "ELECTION_POSITION",
      positionId,
      null
    );
  }

  @Transactional
  public ElectionCandidateResponse assign(
    UUID electionId,
    UUID positionId,
    AssignElectionCandidateRequest request
  ) {
    Election election = requireElectionForUpdate(electionId);
    requireMutableElection(election, "contestants cannot be assigned");
    ElectionPosition position = positionRepository.findByIdAndElectionIdForUpdate(positionId, electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election position was not found."));

    ContestantApplication contestant = contestantRepository.findByIdForUpdate(request.contestantId())
      .orElseThrow(() -> new ResourceNotFoundException("Contestant application was not found."));
    if (contestant.getStatus() != ContestantApplicationStatus.APPROVED) {
      throw new BusinessRuleException("Only approved contestants can be assigned.");
    }
    if (contestant.getUser() == null
      || contestant.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
      throw new BusinessRuleException("The contestant's student account must be ACTIVE.");
    }
    if (contestant.getElectionCategory() == null
      || !election.getCategories().contains(contestant.getElectionCategory())) {
      throw new BusinessRuleException("The contestant is not eligible for this election.");
    }
    if (candidateRepository.existsByElectionPositionIdAndContestantId(positionId, contestant.getId())) {
      throw new ConflictException("This contestant is already assigned to the position.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);
    candidateRepository.save(new ElectionPositionCandidate(
      position,
      contestant,
      administrator,
      now
    ));
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_CANDIDATE_ASSIGN,
      "ELECTION_POSITION_CANDIDATE",
      contestant.getId(),
      null
    );
    return ElectionCandidateResponse.from(contestant, now);
  }

  @Transactional(readOnly = true)
  public List<ElectionCandidateResponse> listCandidates(UUID electionId, UUID positionId) {
    requireVisibleElection(electionId);
    ElectionPosition position = positionRepository.findByIdAndElectionId(positionId, electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election position was not found."));
    return candidateRepository.findAllByElectionPositionId(position.getId()).stream()
      .map(candidate -> ElectionCandidateResponse.from(
        candidate.getContestant(),
        candidate.getAssignedAt()
      ))
      .sorted((left, right) -> left.displayName().compareToIgnoreCase(right.displayName()))
      .toList();
  }

  @Transactional
  public void removeCandidate(UUID electionId, UUID positionId, UUID contestantId) {
    Election election = requireElectionForUpdate(electionId);
    requireMutableElection(election, "contestant assignments cannot be removed");
    if (positionRepository.findByIdAndElectionId(positionId, electionId).isEmpty()) {
      throw new ResourceNotFoundException("Election position was not found.");
    }
    ElectionPositionCandidate assignment =
      candidateRepository.findByElectionPositionIdAndContestantId(positionId, contestantId)
        .orElseThrow(() -> new ResourceNotFoundException("Candidate assignment was not found."));

    User administrator = currentUserService.requireAuthenticatedUser();
    candidateRepository.delete(assignment);
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_CANDIDATE_REMOVE,
      "ELECTION_POSITION_CANDIDATE",
      contestantId,
      null
    );
  }

  private Election requireElectionForUpdate(UUID electionId) {
    return electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
  }

  private Election requireVisibleElection(UUID electionId) {
    Election election = electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    if (election.getStatus() == ElectionStatus.DRAFT) {
      User currentUser = currentUserService.requireAuthenticatedUser();
      if (!currentUser.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
        throw new ResourceNotFoundException("Election not found.");
      }
    }
    return election;
  }

  private void requireMutableElection(Election election, String message) {
    if (election.getStatus() != ElectionStatus.DRAFT
      && election.getStatus() != ElectionStatus.PUBLISHED) {
      throw new ConflictException(
        "Only draft or published elections can be modified; " + message + "."
      );
    }
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
