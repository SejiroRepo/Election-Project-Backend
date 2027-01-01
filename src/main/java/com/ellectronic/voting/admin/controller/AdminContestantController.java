package com.ellectronic.voting.admin.controller;

import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.admin.dto.AdminContestantCreationRequest;
import com.ellectronic.voting.admin.dto.AdminContestantCreationResponse;
import com.ellectronic.voting.admin.service.AdminContestantCreationService;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.service.ContestantReviewService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/contestants")
public class AdminContestantController {

  private final ContestantReviewService contestantReviewService;
  private final AdminContestantCreationService adminContestantCreationService;

  public AdminContestantController(
    ContestantReviewService contestantReviewService,
    AdminContestantCreationService adminContestantCreationService
  ) {
    this.contestantReviewService = contestantReviewService;
    this.adminContestantCreationService = adminContestantCreationService;
  }

  @PostMapping
  @PreAuthorize(AdminAuthorizations.CONTESTANT_APPROVE)
  public ResponseEntity<ApiResponse<AdminContestantCreationResponse>> create(
    @RequestParam UUID studentId,
    @Valid @RequestBody AdminContestantCreationRequest request
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Contestant application created and contestant role assigned",
        adminContestantCreationService.create(studentId, request)
      )
    );
  }

  @PatchMapping("/{contestantId}/approve")
  @PreAuthorize(AdminAuthorizations.CONTESTANT_APPROVE)
  public ResponseEntity<ApiResponse<ContestantApplicationResponse>> approve(@PathVariable UUID contestantId) {
    return ResponseEntity.ok(
      ApiResponse.success("Contestant application approved", contestantReviewService.approve(contestantId))
    );
  }

  @PatchMapping("/{contestantId}/reject")
  @PreAuthorize(AdminAuthorizations.CONTESTANT_REJECT)
  public ResponseEntity<ApiResponse<ContestantApplicationResponse>> reject(
    @PathVariable UUID contestantId,
    @Valid @RequestBody(required = false) ReviewDecisionRequest request
  ) {
    return ResponseEntity.ok(
      ApiResponse.success("Contestant application rejected", contestantReviewService.reject(contestantId, request))
    );
  }
}