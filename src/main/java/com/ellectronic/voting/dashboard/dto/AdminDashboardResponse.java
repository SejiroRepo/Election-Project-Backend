package com.ellectronic.voting.dashboard.dto;

import com.ellectronic.voting.audit.dto.AdminAuditLogResponse;
import com.ellectronic.voting.election.dto.ElectionSummaryResponse;

import java.util.List;

public record AdminDashboardResponse(
  long totalRegisteredStudents,
  long studentsAwaitingApproval,
  long approvedStudents,
  long rejectedStudents,
  long suspendedStudents,
  long totalContestants,
  long pendingContestants,
  long approvedContestants,
  long totalElections,
  long draftElections,
  long publishedElections,
  long ongoingElections,
  long completedElections,
  long cancelledElections,
  long electionParticipants,
  List<ElectionSummaryResponse> recentElections,
  List<AdminAuditLogResponse> recentAdministrativeActivities
) {
}
