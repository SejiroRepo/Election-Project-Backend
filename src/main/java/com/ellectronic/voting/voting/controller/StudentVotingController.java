package com.ellectronic.voting.voting.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import com.ellectronic.voting.voting.dto.AvailableElectionResponse;
import com.ellectronic.voting.voting.dto.ElectionBallotResponse;
import com.ellectronic.voting.voting.dto.VoteConfirmationResponse;
import com.ellectronic.voting.voting.dto.VoteSubmissionRequest;
import com.ellectronic.voting.voting.dto.VotingStatusResponse;
import com.ellectronic.voting.voting.service.VotingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/student/elections")
public class StudentVotingController {

  private final VotingService votingService;

  public StudentVotingController(VotingService votingService) {
    this.votingService = votingService;
  }

  @GetMapping("/available")
  @PreAuthorize(AdminAuthorizations.ELECTION_VIEW)
  public ResponseEntity<ApiResponse<List<AvailableElectionResponse>>> available() {
    return ResponseEntity.ok(ApiResponse.success(
      "Available elections retrieved successfully",
      votingService.available()
    ));
  }

  @GetMapping("/{electionId}/ballot")
  @PreAuthorize(AdminAuthorizations.ELECTION_VIEW)
  public ResponseEntity<ApiResponse<ElectionBallotResponse>> ballot(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Election ballot retrieved successfully",
      votingService.ballot(electionId)
    ));
  }

  @PostMapping("/{electionId}/votes")
  @PreAuthorize(AdminAuthorizations.STUDENT_CAST_VOTE)
  public ResponseEntity<ApiResponse<VoteConfirmationResponse>> submit(
    @PathVariable UUID electionId,
    @Valid @RequestBody VoteSubmissionRequest request
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Your vote has been successfully recorded",
      votingService.submit(electionId, request)
    ));
  }

  @GetMapping("/{electionId}/voting-status")
  @PreAuthorize(AdminAuthorizations.VOTE_CONFIRMATION_VIEW)
  public ResponseEntity<ApiResponse<VotingStatusResponse>> status(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Voting status retrieved successfully",
      votingService.status(electionId)
    ));
  }

  @GetMapping("/{electionId}/vote-confirmation")
  @PreAuthorize(AdminAuthorizations.VOTE_CONFIRMATION_VIEW)
  public ResponseEntity<ApiResponse<VoteConfirmationResponse>> confirmation(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Voting confirmation retrieved successfully",
      votingService.confirmation(electionId)
    ));
  }
}
