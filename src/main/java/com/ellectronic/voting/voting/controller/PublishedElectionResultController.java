package com.ellectronic.voting.voting.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import com.ellectronic.voting.voting.dto.ElectionResultResponse;
import com.ellectronic.voting.voting.service.ElectionResultService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/elections")
public class PublishedElectionResultController {

  private final ElectionResultService resultService;

  public PublishedElectionResultController(ElectionResultService resultService) {
    this.resultService = resultService;
  }

  @GetMapping("/{electionId}/results")
  @PreAuthorize(AdminAuthorizations.ELECTION_RESULTS_VIEW)
  public ResponseEntity<ApiResponse<ElectionResultResponse>> published(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Published election results retrieved successfully",
      resultService.published(electionId)
    ));
  }
}
