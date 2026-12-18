package com.ellectronic.voting.voting.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import com.ellectronic.voting.voting.dto.ElectionParticipationStatisticsResponse;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/elections")
public class AdminElectionResultController {

  private final ElectionResultService resultService;

  public AdminElectionResultController(ElectionResultService resultService) {
    this.resultService = resultService;
  }

  @GetMapping("/{electionId}/results")
  @PreAuthorize(AdminAuthorizations.ELECTION_RESULTS_VIEW)
  public ResponseEntity<ApiResponse<ElectionResultResponse>> results(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election results retrieved successfully",
      resultService.calculated(electionId)
    ));
  }

  @PostMapping("/{electionId}/results/verify")
  @PreAuthorize(AdminAuthorizations.ELECTION_RESULTS_VERIFY)
  public ResponseEntity<ApiResponse<ElectionResultResponse>> verify(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election results verified successfully",
      resultService.verify(electionId)
    ));
  }

  @PostMapping("/{electionId}/results/publish")
  @PreAuthorize(AdminAuthorizations.ELECTION_RESULTS_PUBLISH)
  public ResponseEntity<ApiResponse<ElectionResultResponse>> publish(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election results published successfully",
      resultService.publish(electionId)
    ));
  }

  @GetMapping("/{electionId}/participation-statistics")
  @PreAuthorize(AdminAuthorizations.ELECTION_PARTICIPATION_VIEW)
  public ResponseEntity<ApiResponse<ElectionParticipationStatisticsResponse>> participation(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election participation statistics retrieved successfully",
      resultService.participation(electionId)
    ));
  }
}
