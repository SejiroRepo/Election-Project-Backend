package com.ellectronic.voting.dashboard.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.audit.dto.AdminAuditLogResponse;
import com.ellectronic.voting.audit.repository.AdminAuditLogRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.dashboard.dto.AdminDashboardResponse;
import com.ellectronic.voting.dashboard.dto.StudentDashboardResponse;
import com.ellectronic.voting.dashboard.dto.StudentProfileSummary;
import com.ellectronic.voting.election.dto.ElectionSummaryResponse;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class DashboardFacade {

  private final UserRepository userRepository;
  private final ContestantApplicationRepository contestantRepository;
  private final ElectionRepository electionRepository;
  private final ElectionParticipationRepository participationRepository;
  private final ElectionResultRepository electionResultRepository;
  private final AdminAuditLogRepository auditLogRepository;
  private final Clock clock;

  public DashboardFacade(
    UserRepository userRepository,
    ContestantApplicationRepository contestantRepository,
    ElectionRepository electionRepository,
    ElectionParticipationRepository participationRepository,
    ElectionResultRepository electionResultRepository,
    AdminAuditLogRepository auditLogRepository,
    Clock clock
  ) {
    this.userRepository = userRepository;
    this.contestantRepository = contestantRepository;
    this.electionRepository = electionRepository;
    this.participationRepository = participationRepository;
    this.electionResultRepository = electionResultRepository;
    this.auditLogRepository = auditLogRepository;
    this.clock = clock;
  }

  @Cacheable(cacheNames = "adminDashboard", key = "'shared'")
  public AdminDashboardResponse adminDashboard() {
    long participants = participationRepository.count();

    var recentElections = electionRepository.findAll(
      PageRequest.of(0, 5, org.springframework.data.domain.Sort.by(
        org.springframework.data.domain.Sort.Direction.DESC,
        "createdAt"
      ))
    ).getContent();

    var recentAudit = auditLogRepository.findTop5ByOrderByOccurredAtDesc()
      .stream()
      .map(AdminAuditLogResponse::from)
      .toList();

    return new AdminDashboardResponse(
      userRepository.countStudents(),
      userRepository.countStudentsByStatus(AccountStatus.PENDING),
      userRepository.countStudentsByStatus(AccountStatus.ACTIVE),
      userRepository.countStudentsByStatus(AccountStatus.REJECTED),
      userRepository.countStudentsByStatus(AccountStatus.SUSPENDED),
      contestantRepository.count(),
      contestantRepository.countByStatus(ContestantApplicationStatus.PENDING),
      contestantRepository.countByStatus(ContestantApplicationStatus.APPROVED),
      electionRepository.count(),
      electionRepository.countByStatus(ElectionStatus.DRAFT),
      electionRepository.countByStatus(ElectionStatus.PUBLISHED),
      electionRepository.countByStatus(ElectionStatus.ONGOING),
      electionRepository.countByStatus(ElectionStatus.COMPLETED),
      electionRepository.countByStatus(ElectionStatus.CANCELLED),
      participants,
      recentElections.stream().map(ElectionSummaryResponse::from).toList(),
      recentAudit
    );
  }

  @Cacheable(cacheNames = "studentDashboard", key = "#studentId")
  public StudentDashboardResponse studentDashboard(UUID studentId) {
    User student = userRepository.findById(studentId)
      .orElseThrow(() -> new ResourceNotFoundException("Student was not found."));
    if (!student.hasRole(RoleName.STUDENT)) {
      throw new ResourceNotFoundException("Student was not found.");
    }

    LocalDateTime now = LocalDateTime.now(clock);
    var available = electionRepository.findAvailableForVoting(now)
      .stream()
      .map(ElectionSummaryResponse::from)
      .toList();

    var participated = participationRepository.findParticipatedElections(studentId)
      .stream()
      .map(ElectionSummaryResponse::from)
      .toList();

    var published = electionResultRepository
      .findAllByResultStatus(ElectionResultStatus.PUBLISHED)
      .stream()
      .map(result -> ElectionSummaryResponse.from(result.getElection()))
      .toList();

    return new StudentDashboardResponse(
      new StudentProfileSummary(
        student.getId(),
        student.getFirstName(),
        student.getLastName(),
        student.getMatricNumber(),
        student.getAccountStatus()
      ),
      available,
      participated,
      published
    );
  }
}
