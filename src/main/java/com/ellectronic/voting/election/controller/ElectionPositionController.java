package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.ElectionCandidateResponse;
import com.ellectronic.voting.election.dto.ElectionPositionResponse;
import com.ellectronic.voting.election.service.ElectionPositionService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/elections")
public class ElectionPositionController {

  private final ElectionPositionService positionService;

  public ElectionPositionController(ElectionPositionService positionService) {
    this.positionService = positionService;
  }

  @GetMapping("/{electionId}/positions")
  @PreAuthorize(AdminAuthorizations.ELECTION_POSITION_VIEW)
  public ResponseEntity<ApiResponse<List<ElectionPositionResponse>>> list(
    @PathVariable UUID electionId
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Election positions retrieved successfully",
        positionService.list(electionId)
      )
    );
  }

  @GetMapping("/{electionId}/positions/{positionId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_POSITION_VIEW)
  public ResponseEntity<ApiResponse<ElectionPositionResponse>> get(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Election position retrieved successfully",
        positionService.get(electionId, positionId)
      )
    );
  }

  @GetMapping("/{electionId}/positions/{positionId}/candidates")
  @PreAuthorize(AdminAuthorizations.ELECTION_CANDIDATE_VIEW)
  public ResponseEntity<ApiResponse<List<ElectionCandidateResponse>>> listCandidates(
    @PathVariable UUID electionId,
    @PathVariable UUID positionId
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Election candidates retrieved successfully",
        positionService.listCandidates(electionId, positionId)
      )
    );
  }
}
