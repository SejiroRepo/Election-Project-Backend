package com.ellectronic.voting.reporting.service;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.reporting.dto.ElectionParticipationReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionResultsReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionSummaryReportResponse;
import com.ellectronic.voting.reporting.dto.ReportExportPayload;
import com.ellectronic.voting.reporting.enums.ElectionReportType;
import com.ellectronic.voting.reporting.enums.ReportExportFormat;
import com.ellectronic.voting.reporting.export.CsvReportFormatter;
import com.ellectronic.voting.reporting.export.XlsxReportFormatter;
import com.ellectronic.voting.testsupport.TestUsers;
import com.ellectronic.voting.voting.dto.ElectionCandidateResultResponse;
import com.ellectronic.voting.voting.dto.ElectionParticipationStatisticsResponse;
import com.ellectronic.voting.voting.dto.ElectionPositionResultResponse;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.entity.ElectionResult;
import com.ellectronic.voting.voting.enums.ElectionResultStatus;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectionReportAndExportServiceTest {

  @Mock private ElectionRepository electionRepository;
  @Mock private ElectionPositionRepository positionRepository;
  @Mock private ElectionPositionCandidateRepository candidateRepository;
  @Mock private ElectionResultRepository electionResultRepository;
  @Mock private ElectionResultService electionResultService;

  private ElectionReportService reportService;
  private ElectionReportExportService exportService;
  private User admin;
  private Election election;

  @BeforeEach
  void setUp() {
    reportService = new ElectionReportService(
      electionRepository,
      positionRepository,
      candidateRepository,
      electionResultRepository,
      electionResultService
    );
    exportService = new ElectionReportExportService(
      reportService,
      new CsvReportFormatter(),
      new XlsxReportFormatter()
    );
    admin = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
    ElectionCategory category = new ElectionCategory("PRESIDENTIAL", admin);
    TestUsers.assignField(category, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));

    LocalDateTime now = LocalDateTime.of(2026, 12, 19, 10, 0);
    election = new Election("Student Union 2026", "Main", now.minusDays(2), now.minusDays(1), admin, Set.of(category), now.minusDays(5));
    TestUsers.assignField(election, "id", UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));
    election.publish(admin, now.minusDays(4));
    election.close(admin, now.minusHours(5));
  }

  @Test
  void summaryReportReusesParticipationServiceAndAggregateCounts() {
    ElectionResult result = new ElectionResult(election);
    result.verify(admin, LocalDateTime.of(2026, 12, 19, 8, 0));
    result.publish(admin, LocalDateTime.of(2026, 12, 19, 9, 0));

    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(electionResultService.participation(election.getId())).thenReturn(
      new ElectionParticipationStatisticsResponse(election.getId(), 200, 150, 50, new BigDecimal("75.00"))
    );
    when(positionRepository.countByElectionId(election.getId())).thenReturn(3L);
    when(candidateRepository.countByElectionPositionElectionId(election.getId())).thenReturn(8L);
    when(electionResultRepository.findByElectionId(election.getId())).thenReturn(Optional.of(result));

    ElectionSummaryReportResponse summary = reportService.summary(election.getId());

    assertThat(summary.electionId()).isEqualTo(election.getId());
    assertThat(summary.title()).isEqualTo("Student Union 2026");
    assertThat(summary.totalEligibleStudents()).isEqualTo(200);
    assertThat(summary.totalParticipants()).isEqualTo(150);
    assertThat(summary.participationPercentage()).isEqualByComparingTo("75.00");
    assertThat(summary.totalPositions()).isEqualTo(3);
    assertThat(summary.totalCandidates()).isEqualTo(8);
    assertThat(summary.resultStatus()).isEqualTo(ElectionResultStatus.PUBLISHED);
    assertThat(summary.resultsPublished()).isTrue();
    verify(electionResultService).participation(election.getId());
    verify(positionRepository).countByElectionId(election.getId());
    verify(candidateRepository).countByElectionPositionElectionId(election.getId());
  }

  @Test
  void resultsReportReusesElectionResultServiceAndHandlesUnpublishedAndZeroVotes() {
    UUID posId = UUID.randomUUID();
    ElectionResultResponse calculated = new ElectionResultResponse(
      election.getId(),
      election.getTitle(),
      election.getStatus().name(),
      ElectionResultStatus.UNVERIFIED,
      null,
      null,
      List.of(new ElectionPositionResultResponse(posId, "Secretary", 0L, false, false, null, List.of()))
    );
    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(electionResultService.calculated(election.getId())).thenReturn(calculated);

    ElectionResultsReportResponse report = reportService.results(election.getId());

    assertThat(report.resultStatus()).isEqualTo(ElectionResultStatus.UNVERIFIED);
    assertThat(report.verified()).isFalse();
    assertThat(report.published()).isFalse();
    assertThat(report.positions()).hasSize(1);
    assertThat(report.positions().get(0).totalVotes()).isZero();
    verify(electionResultService).calculated(election.getId());
  }

  @Test
  void participationReportHandlesZeroEligibleStudents() {
    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(electionResultService.participation(election.getId())).thenReturn(
      new ElectionParticipationStatisticsResponse(election.getId(), 0, 0, 0, new BigDecimal("0.00"))
    );

    ElectionParticipationReportResponse report = reportService.participation(election.getId());

    assertThat(report.totalEligibleStudents()).isZero();
    assertThat(report.totalParticipants()).isZero();
    assertThat(report.totalNonParticipants()).isZero();
    assertThat(report.participationPercentage()).isEqualByComparingTo("0.00");
  }

  @Test
  void unknownElectionThrowsResourceNotFoundException() {
    UUID missingId = UUID.randomUUID();
    when(electionRepository.findById(missingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> reportService.summary(missingId)).isInstanceOf(ResourceNotFoundException.class);
    assertThatThrownBy(() -> reportService.results(missingId)).isInstanceOf(ResourceNotFoundException.class);
    assertThatThrownBy(() -> reportService.participation(missingId)).isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void csvExportEscapesCommasQuotesAndNeutralizesFormulaInjection() {
    UUID posId = UUID.randomUUID();
    UUID contestantId = UUID.randomUUID();
    ElectionCandidateResultResponse maliciousCandidate = new ElectionCandidateResultResponse(
      contestantId,
      "=CMD|' /C calc'!A0, \"Quoted\"",
      12L,
      new BigDecimal("100.00"),
      1
    );
    ElectionResultResponse calculated = new ElectionResultResponse(
      election.getId(),
      "+SUM(A1:A2)",
      election.getStatus().name(),
      ElectionResultStatus.PUBLISHED,
      LocalDateTime.of(2026, 12, 19, 8, 0),
      LocalDateTime.of(2026, 12, 19, 9, 0),
      List.of(new ElectionPositionResultResponse(
        posId,
        "@President",
        12L,
        true,
        false,
        maliciousCandidate,
        List.of(maliciousCandidate)
      ))
    );

    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(electionResultService.calculated(election.getId())).thenReturn(calculated);

    ReportExportPayload payload = exportService.export(
      election.getId(),
      ElectionReportType.RESULTS,
      ReportExportFormat.CSV
    );

    String csv = new String(payload.content(), StandardCharsets.UTF_8);
    assertThat(payload.contentType()).isEqualTo("text/csv; charset=UTF-8");
    assertThat(payload.filename()).endsWith("-results-report.csv");
    assertThat(csv).startsWith("Election Title,Result Status,Position,Candidate Name,Votes,Percentage,Rank,Winner,Is Tie\r\n");
    assertThat(csv).contains("'+SUM(A1:A2)");
    assertThat(csv).contains("'@President");
    assertThat(csv).contains("\"'=CMD|' /C calc'!A0, \"\"Quoted\"\"\"");
  }

  @Test
  void xlsxExportGeneratesReadableWorkbookWithExpectedSheetAndHeaders() throws Exception {
    when(electionRepository.findById(election.getId())).thenReturn(Optional.of(election));
    when(electionResultService.participation(election.getId())).thenReturn(
      new ElectionParticipationStatisticsResponse(election.getId(), 100, 60, 40, new BigDecimal("60.00"))
    );

    ReportExportPayload payload = exportService.export(
      election.getId(),
      ElectionReportType.PARTICIPATION,
      ReportExportFormat.XLSX
    );

    assertThat(payload.contentType())
      .isEqualTo("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    assertThat(payload.filename()).isEqualTo("student-union-2026-participation-report.xlsx");

    try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(payload.content()))) {
      Sheet sheet = workbook.getFirstSheet();
      assertThat(sheet.getName()).isEqualTo("Participation");
      List<Row> rows = sheet.read();
      assertThat(rows.get(0).getCellText(0)).isEqualTo("Metric");
      assertThat(rows.get(0).getCellText(1)).isEqualTo("Value");
      assertThat(rows).anySatisfy(row -> {
        assertThat(row.getCellText(0)).isEqualTo("Total Eligible Students");
        assertThat(row.getCellText(1)).isEqualTo("100");
      });
      assertThat(rows).anySatisfy(row -> {
        assertThat(row.getCellText(0)).isEqualTo("Participation Percentage");
        assertThat(row.getCellText(1)).isEqualTo("60.00%");
      });
    }
  }
}
