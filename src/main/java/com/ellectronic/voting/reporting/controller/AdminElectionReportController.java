package com.ellectronic.voting.reporting.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.reporting.dto.ElectionParticipationReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionResultsReportResponse;
import com.ellectronic.voting.reporting.dto.ElectionSummaryReportResponse;
import com.ellectronic.voting.reporting.dto.ReportExportPayload;
import com.ellectronic.voting.reporting.enums.ElectionReportType;
import com.ellectronic.voting.reporting.enums.ReportExportFormat;
import com.ellectronic.voting.reporting.service.ElectionReportExportService;
import com.ellectronic.voting.reporting.service.ElectionReportService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/elections")
public class AdminElectionReportController {

  private final ElectionReportService reportService;
  private final ElectionReportExportService exportService;

  public AdminElectionReportController(
    ElectionReportService reportService,
    ElectionReportExportService exportService
  ) {
    this.reportService = reportService;
    this.exportService = exportService;
  }

  @GetMapping("/{electionId}/reports/summary")
  @PreAuthorize(AdminAuthorizations.REPORTS_VIEW)
  public ResponseEntity<ApiResponse<ElectionSummaryReportResponse>> summary(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election summary report retrieved successfully",
      reportService.summary(electionId)
    ));
  }

  @GetMapping("/{electionId}/reports/results")
  @PreAuthorize(AdminAuthorizations.REPORTS_VIEW)
  public ResponseEntity<ApiResponse<ElectionResultsReportResponse>> results(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election results report retrieved successfully",
      reportService.results(electionId)
    ));
  }

  @GetMapping("/{electionId}/reports/participation")
  @PreAuthorize(AdminAuthorizations.REPORTS_VIEW)
  public ResponseEntity<ApiResponse<ElectionParticipationReportResponse>> participation(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election participation report retrieved successfully",
      reportService.participation(electionId)
    ));
  }

  @GetMapping("/{electionId}/reports/export")
  @PreAuthorize(AdminAuthorizations.REPORTS_VIEW)
  public ResponseEntity<byte[]> export(
    @PathVariable UUID electionId,
    @RequestParam ElectionReportType type,
    @RequestParam ReportExportFormat format
  ) {
    ReportExportPayload payload = exportService.export(electionId, type, format);

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.parseMediaType(payload.contentType()));
    headers.setContentDisposition(ContentDisposition.attachment().filename(payload.filename()).build());
    headers.setContentLength(payload.content().length);

    return ResponseEntity.ok()
      .headers(headers)
      .body(payload.content());
  }
}
