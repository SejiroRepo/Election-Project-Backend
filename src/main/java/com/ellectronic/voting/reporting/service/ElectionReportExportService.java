package com.ellectronic.voting.reporting.service;

import com.ellectronic.voting.contestant.dto.ContestantCategorySummaryResponse;
import com.ellectronic.voting.reporting.dto.ElectionParticipationReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionResultsReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionSummaryReportResponse;
import com.ellectronic.voting.reporting.dto.ReportExportPayload;
import com.ellectronic.voting.reporting.enums.ElectionReportType;
import com.ellectronic.voting.reporting.enums.ReportExportFormat;
import com.ellectronic.voting.reporting.export.CsvReportFormatter;
import com.ellectronic.voting.reporting.export.ReportTable;
import com.ellectronic.voting.reporting.export.XlsxReportFormatter;
import com.ellectronic.voting.voting.dto.ElectionCandidateResultResponse;
import com.ellectronic.voting.voting.dto.ElectionPositionResultResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ElectionReportExportService {

  private final ElectionReportService reportService;
  private final CsvReportFormatter csvFormatter;
  private final XlsxReportFormatter xlsxFormatter;

  public ElectionReportExportService(
    ElectionReportService reportService,
    CsvReportFormatter csvFormatter,
    XlsxReportFormatter xlsxFormatter
  ) {
    this.reportService = reportService;
    this.csvFormatter = csvFormatter;
    this.xlsxFormatter = xlsxFormatter;
  }

  @Transactional(readOnly = true)
  public ReportExportPayload export(
    UUID electionId,
    ElectionReportType type,
    ReportExportFormat format
  ) {
    ReportTable table;
    String electionTitle;

    switch (type) {
      case SUMMARY -> {
        ElectionSummaryReportResponse summary = reportService.summary(electionId);
        electionTitle = summary.title();
        table = buildSummaryTable(summary);
      }
      case RESULTS -> {
        ElectionResultsReportResponse results = reportService.results(electionId);
        electionTitle = results.electionTitle();
        table = buildResultsTable(results);
      }
      case PARTICIPATION -> {
        ElectionParticipationReportResponse participation = reportService.participation(electionId);
        electionTitle = participation.electionTitle();
        table = buildParticipationTable(participation);
      }
      default -> throw new IllegalArgumentException("Unsupported report type: " + type);
    }

    byte[] content = switch (format) {
      case CSV -> csvFormatter.format(table);
      case XLSX -> xlsxFormatter.format(table);
    };

    String filename = buildFilename(electionTitle, type, format);
    return new ReportExportPayload(filename, format.contentType(), content);
  }

  private ReportTable buildSummaryTable(ElectionSummaryReportResponse summary) {
    String categories = summary.categories().stream()
      .map(ContestantCategorySummaryResponse::name)
      .collect(Collectors.joining(", "));

    List<List<String>> rows = List.of(
      List.of("Election ID", summary.electionId().toString()),
      List.of("Title", safe(summary.title())),
      List.of("Categories", categories),
      List.of("Election Status", summary.status().name()),
      List.of("Start Date", formatDate(summary.startDate())),
      List.of("End Date", formatDate(summary.endDate())),
      List.of("Total Eligible Students", Long.toString(summary.totalEligibleStudents())),
      List.of("Total Participants", Long.toString(summary.totalParticipants())),
      List.of("Participation Percentage", summary.participationPercentage().toPlainString() + "%"),
      List.of("Total Positions", Long.toString(summary.totalPositions())),
      List.of("Total Candidates", Long.toString(summary.totalCandidates())),
      List.of("Result Status", summary.resultStatus().name()),
      List.of("Results Published", Boolean.toString(summary.resultsPublished())),
      List.of("Election Created At", formatDate(summary.createdAt())),
      List.of("Election Published At", formatDate(summary.publishedAt())),
      List.of("Results Published At", formatDate(summary.resultsPublishedAt()))
    );

    return new ReportTable("Election Summary", List.of("Metric", "Value"), rows);
  }

  private ReportTable buildResultsTable(ElectionResultsReportResponse results) {
    List<String> headers = List.of(
      "Election Title",
      "Result Status",
      "Position",
      "Candidate Name",
      "Votes",
      "Percentage",
      "Rank",
      "Winner",
      "Is Tie"
    );

    List<List<String>> rows = new ArrayList<>();
    for (ElectionPositionResultResponse position : results.positions()) {
      if (position.candidates().isEmpty()) {
        rows.add(List.of(
          safe(results.electionTitle()),
          results.resultStatus().name(),
          safe(position.positionName()),
          "",
          "0",
          "0.00%",
          "",
          "false",
          Boolean.toString(position.isTie())
        ));
        continue;
      }

      UUID winnerId = position.winner() == null ? null : position.winner().contestantId();
      for (ElectionCandidateResultResponse candidate : position.candidates()) {
        boolean isWinner = winnerId != null && winnerId.equals(candidate.contestantId());
        rows.add(List.of(
          safe(results.electionTitle()),
          results.resultStatus().name(),
          safe(position.positionName()),
          safe(candidate.candidateName()),
          Long.toString(candidate.votes()),
          candidate.percentage().toPlainString() + "%",
          Integer.toString(candidate.rank()),
          Boolean.toString(isWinner),
          Boolean.toString(position.isTie())
        ));
      }
    }

    return new ReportTable("Election Results", headers, rows);
  }

  private ReportTable buildParticipationTable(ElectionParticipationReportResponse participation) {
    List<List<String>> rows = List.of(
      List.of("Election ID", participation.electionId().toString()),
      List.of("Election Title", safe(participation.electionTitle())),
      List.of("Election Status", participation.electionStatus().name()),
      List.of("Start Date", formatDate(participation.startDate())),
      List.of("End Date", formatDate(participation.endDate())),
      List.of("Total Eligible Students", Long.toString(participation.totalEligibleStudents())),
      List.of("Total Participants", Long.toString(participation.totalParticipants())),
      List.of("Total Non-Participants", Long.toString(participation.totalNonParticipants())),
      List.of("Participation Percentage", participation.participationPercentage().toPlainString() + "%")
    );

    return new ReportTable("Participation", List.of("Metric", "Value"), rows);
  }

  private String buildFilename(String electionTitle, ElectionReportType type, ReportExportFormat format) {
    String slug = safe(electionTitle)
      .toLowerCase(Locale.ROOT)
      .replaceAll("[^a-z0-9]+", "-")
      .replaceAll("^-+|-+$", "");
    if (slug.isEmpty()) {
      slug = "election";
    }
    if (slug.length() > 40) {
      slug = slug.substring(0, 40).replaceAll("-+$", "");
    }
    return slug + "-" + type.name().toLowerCase(Locale.ROOT) + "-report." + format.extension();
  }

  private String formatDate(LocalDateTime value) {
    return value == null ? "" : value.toString();
  }

  private String safe(String value) {
    return value == null ? "" : value;
  }
}
