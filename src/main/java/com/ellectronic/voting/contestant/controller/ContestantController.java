package com.ellectronic.voting.contestant.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.contestant.dto.ContestantApplicationRequest;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.dto.ContestantDashboardResponse;
import com.ellectronic.voting.contestant.service.ContestantSelfService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contestants")
public class ContestantController {

  private final ContestantSelfService contestantSelfService;

  public ContestantController(ContestantSelfService contestantSelfService) {
    this.contestantSelfService = contestantSelfService;
  }

  @PostMapping("/apply")
  @PreAuthorize(AdminAuthorizations.CONTESTANT_APPLY)
  public ResponseEntity<ApiResponse<ContestantApplicationResponse>> apply(
    @Valid @RequestBody ContestantApplicationRequest request
  ) {
    ContestantApplicationResponse response = contestantSelfService.apply(request);
    return ResponseEntity
      .status(HttpStatus.CREATED)
      .body(ApiResponse.success(
        "Contestant application submitted successfully. Await administrator review.",
        response
      ));
  }

  @GetMapping("/my-application")
  @PreAuthorize(AdminAuthorizations.CONTESTANT_SELF_VIEW)
  public ResponseEntity<ApiResponse<ContestantApplicationResponse>> myApplication() {
    return ResponseEntity.ok(ApiResponse.success(
      "Contestant application retrieved successfully",
      contestantSelfService.myApplication()
    ));
  }

  @GetMapping("/dashboard")
  @PreAuthorize(AdminAuthorizations.CONTESTANT_DASHBOARD_VIEW)
  public ResponseEntity<ApiResponse<ContestantDashboardResponse>> dashboard() {
    return ResponseEntity.ok(ApiResponse.success(
      "Contestant dashboard retrieved successfully",
      contestantSelfService.dashboard()
    ));
  }
}
