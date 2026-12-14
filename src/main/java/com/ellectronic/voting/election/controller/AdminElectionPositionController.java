package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.AssignElectionCandidateRequest;
import com.ellectronic.voting.election.dto.CreateElectionPositionRequest;
import com.ellectronic.voting.election.dto.ElectionCandidateResponse;
import com.ellectronic.voting.election.dto.ElectionPositionResponse;
import com.ellectronic.voting.election.dto.UpdateElectionPositionRequest;
import com.ellectronic.voting.election.service.ElectionPositionService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/elections")
public class AdminElectionPositionController {

  private final ElectionPositionService positionService;

  public AdminElectionPositionController(ElectionPositionService positionService) {
    this.positionService = positionService;
  }

  @PostMapping("/{electionId}/positions")
  @PreAuthorize(AdminAuthorizations.ELECTION_POSITION_CREATE)
  public ResponseEntity<ApiResponse<ElectionPositionResponse>> create(
    @PathVariable UUID electionId,
    @Valid @RequestBody CreateElectionPositionRequest request
  ) {
    return ResponseEntity.status(HttpStatus.CREATED).body(
      ApiResponse.success(
        "Election position created successfully",
        positionService.create(electionId, request)
      )
    );
  }

  @PatchMapping("/{electionId}/positions/{positionId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_POSITION_UPDATE)
  public ResponseEntity<ApiResponse<ElectionPositionResponse>> update(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId,
    @Valid @RequestBody UpdateElectionPositionRequest request
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Election position updated successfully",
        positionService.update(electionId, positionId, request)
      )
    );
  }

  @DeleteMapping("/{electionId}/positions/{positionId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_POSITION_DELETE)
  public ResponseEntity<ApiResponse<Void>> delete(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId
  ) {
    positionService.delete(electionId, positionId);
    return ResponseEntity.ok(ApiResponse.success("Election position deleted successfully"));
  }

  @PostMapping("/{electionId}/positions/{positionId}/candidates")
  @PreAuthorize(AdminAuthorizations.ELECTION_CANDIDATE_ASSIGN)
  public ResponseEntity<ApiResponse<ElectionCandidateResponse>> assign(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId,
    @Valid @RequestBody AssignElectionCandidateRequest request
  ) {
    return ResponseEntity.status(HttpStatus.CREATED).body(
      ApiResponse.success(
        "Contestant assigned successfully",
        positionService.assign(electionId, positionId, request)
      )
    );
  }

  @DeleteMapping("/{electionId}/positions/{positionId}/candidates/{contestantId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_CANDIDATE_REMOVE)
  public ResponseEntity<ApiResponse<Void>> remove(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId,
    @PathVariable UUID contestantId
  ) {
    positionService.removeCandidate(electionId, positionId, contestantId);
    return ResponseEntity.ok(ApiResponse.success("Candidate assignment removed successfully"));
  }
}
