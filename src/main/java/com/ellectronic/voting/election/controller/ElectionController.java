package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.ElectionResponse;
import com.ellectronic.voting.election.dto.ElectionSummaryResponse;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.service.ElectionService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/elections")
public class ElectionController {

  private final ElectionService electionService;

  public ElectionController(ElectionService electionService) {
    this.electionService = electionService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.ELECTION_VIEW)
  public ResponseEntity<ApiResponse<PageResponse<ElectionSummaryResponse>>> list(
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    @RequestParam(required = false) ElectionStatus status,
    @RequestParam(required = false) String sortBy,
    @RequestParam(required = false) String direction
  ) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Elections retrieved successfully",
        electionService.list(page, size, status, sortBy, direction)
      )
    );
  }

  @GetMapping("/{electionId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_VIEW)
  public ResponseEntity<ApiResponse<ElectionResponse>> get(@PathVariable UUID electionId) {
    return ResponseEntity.ok(
      ApiResponse.success(
        "Election retrieved successfully",
        electionService.get(electionId)
      )
    );
  }
}
