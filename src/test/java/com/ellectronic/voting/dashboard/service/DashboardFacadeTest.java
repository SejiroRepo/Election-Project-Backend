package com.ellectronic.voting.dashboard.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.audit.repository.AdminAuditLogRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.dashboard.dto.StudentDashboardResponse;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardFacadeTest {

  @Mock private UserRepository userRepository;
  @Mock private ContestantApplicationRepository contestantRepository;
  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionParticipationRepository participationRepository;
  @Mock private ElectionResultRepository electionResultRepository;
  @Mock private AdminAuditLogRepository auditLogRepository;

  private DashboardFacade facade;
  private User student;

  @BeforeEach
  void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneOffset.UTC);
    student = TestUsers.student(AccountStatus.ACTIVE, "hash");
    TestUsers.assignField(student, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    facade = new DashboardFacade(
      userRepository,
      contestantRepository,
      electionRepository,
      participationRepository,
      electionResultRepository,
      auditLogRepository,
      clock
    );
  }

  @Test
  void studentDashboardUsesAuthenticatedStudentId() {
    when(userRepository.findById(student.getId())).thenReturn(Optional.of(student));
    when(electionRepository.findAvailableForVoting(org.mockito.ArgumentMatchers.any()))
      .thenReturn(List.of());
    when(participationRepository.findParticipatedElections(student.getId()))
      .thenReturn(List.of());
    when(electionResultRepository.findAllByResultStatus(org.mockito.ArgumentMatchers.any()))
      .thenReturn(List.of());

    StudentDashboardResponse response = facade.studentDashboard(student.getId());

    assertThat(response.profile().id()).isEqualTo(student.getId());
    assertThat(response.profile().accountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(response.availableElections()).isEmpty();
  }
}
