package com.ellectronic.voting.reporting.service;

import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantCategorySummaryResponse;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.reporting.dto.ElectionParticipationReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionResultsReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionSummaryReportResponse;
import com.ellectronic.voting.voting.dto.ElectionParticipationStatisticsResponse;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.entity.ElectionResult;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ElectionReportService {

  private final ElectionRepository electionRepository;
  private final ElectionPositionRepository positionRepository;
  private final ElectionPositionCandidateRepository candidateRepository;
  private final ElectionResultRepository electionResultRepository;
  private final ElectionResultService electionResultService;

  public ElectionReportService(
    ElectionRepository electionRepository,
    ElectionPositionRepository positionRepository,
    ElectionPositionCandidateRepository candidateRepository,
    ElectionResultRepository electionResultRepository,
    ElectionResultService electionResultService
  ) {
    this.electionRepository = electionRepository;
    this.positionRepository = positionRepository;
    this.candidateRepository = candidateRepository;
    this.electionResultRepository = electionResultRepository;
    this.electionResultService = electionResultService;
  }

  @Transactional(readOnly = true)
  public ElectionSummaryReportResponse summary(UUID electionId) {
    Election election = requireElection(electionId);
    ElectionParticipationStatisticsResponse participation = electionResultService.participation(electionId);
    long totalPositions = positionRepository.countByElectionId(electionId);
    long totalCandidates = candidateRepository.countByElectionPositionElectionId(electionId);
    ElectionResult result = electionResultRepository.findByElectionId(electionId).orElse(null);
    ElectionResultStatus resultStatus = result == null
      ? ElectionResultStatus.UNVERIFIED
      : result.getResultStatus();

    return new ElectionSummaryReportResponse(
      election.getId(),
      election.getTitle(),
      sortedCategories(election),
      election.getStatus(),
      election.getStartDate(),
      election.getEndDate(),
      participation.totalEligibleStudents(),
      participation.totalParticipants(),
      participation.participationPercentage(),
      totalPositions,
      totalCandidates,
      resultStatus,
      resultStatus == ElectionResultStatus.PUBLISHED,
      election.getCreatedAt(),
      election.getPublishedAt(),
      result == null ? null : result.getPublishedAt()
    );
  }

  @Transactional(readOnly = true)
  public ElectionResultsReportResponse results(UUID electionId) {
    Election election = requireElection(electionId);
    ElectionResultResponse calculated = electionResultService.calculated(electionId);
    ElectionResultStatus status = calculated.resultStatus();

    return new ElectionResultsReportResponse(
      election.getId(),
      calculated.electionTitle(),
      election.getStatus(),
      sortedCategories(election),
      election.getStartDate(),
      election.getEndDate(),
      status,
      status == ElectionResultStatus.VERIFIED || status == ElectionResultStatus.PUBLISHED,
      status == ElectionResultStatus.PUBLISHED,
      calculated.verifiedAt(),
      calculated.publishedAt(),
      calculated.positions()
    );
  }

  @Transactional(readOnly = true)
  public ElectionParticipationReportResponse participation(UUID electionId) {
    Election election = requireElection(electionId);
    ElectionParticipationStatisticsResponse stats = electionResultService.participation(electionId);

    return new ElectionParticipationReportResponse(
      election.getId(),
      election.getTitle(),
      election.getStatus(),
      election.getStartDate(),
      election.getEndDate(),
      stats.totalEligibleStudents(),
      stats.totalParticipants(),
      stats.totalNonParticipants(),
      stats.participationPercentage()
    );
  }

  private Election requireElection(UUID electionId) {
    return electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election was not found."));
  }

  private List<ContestantCategorySummaryResponse> sortedCategories(Election election) {
    return election.getCategories().stream()
      .sorted(Comparator.comparing(category -> category.getName(), String.CASE_INSENSITIVE_ORDER))
      .map(ContestantCategorySummaryResponse::from)
      .toList();
  }
}
