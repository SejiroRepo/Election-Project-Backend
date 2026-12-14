package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.CreateElectionRequest;
import com.ellectronic.voting.election.dto.ElectionResponse;
import com.ellectronic.voting.election.dto.UpdateElectionRequest;
import com.ellectronic.voting.election.service.ElectionService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/elections")
public class AdminElectionController {

  private final ElectionService electionService;

  public AdminElectionController(ElectionService electionService) {
    this.electionService = electionService;
  }

  @PostMapping
  @PreAuthorize(AdminAuthorizations.ELECTION_CREATE)
  public ResponseEntity<ApiResponse<ElectionResponse>> create(
    @Valid @RequestBody CreateElectionRequest request
  ) {
    return ResponseEntity
      .status(HttpStatus.CREATED)
      .body(ApiResponse.success("Election created successfully", electionService.create(request)));
  }

  @PatchMapping("/{electionId}")
  @PreAuthorize(AdminAuthorizations.ELECTION_UPDATE)
  public ResponseEntity<ApiResponse<ElectionResponse>> update(
    @PathVariable UUID electionId,
    @Valid @RequestBody UpdateElectionRequest request
  ) {
    return ResponseEntity.ok(
      ApiResponse.success("Election updated successfully", electionService.update(electionId, request))
    );
  }

  @PatchMapping("/{electionId}/publish")
  @PreAuthorize(AdminAuthorizations.ELECTION_PUBLISH)
  public ResponseEntity<ApiResponse<ElectionResponse>> publish(@PathVariable UUID electionId) {
    return ResponseEntity.ok(
      ApiResponse.success("Election published successfully", electionService.publish(electionId))
    );
  }

  @PatchMapping("/{electionId}/open")
  @PreAuthorize(AdminAuthorizations.ELECTION_OPEN)
  public ResponseEntity<ApiResponse<ElectionResponse>> open(@PathVariable UUID electionId) {
    return ResponseEntity.ok(
      ApiResponse.success("Election opened successfully", electionService.open(electionId))
    );
  }

  @PatchMapping("/{electionId}/close")
  @PreAuthorize(AdminAuthorizations.ELECTION_CLOSE)
  public ResponseEntity<ApiResponse<ElectionResponse>> close(@PathVariable UUID electionId) {
    return ResponseEntity.ok(
      ApiResponse.success("Election closed successfully", electionService.close(electionId))
    );
  }

  @PatchMapping("/{electionId}/cancel")
  @PreAuthorize(AdminAuthorizations.ELECTION_CANCEL)
  public ResponseEntity<ApiResponse<ElectionResponse>> cancel(@PathVariable UUID electionId) {
    return ResponseEntity.ok(
      ApiResponse.success("Election cancelled successfully", electionService.cancel(electionId))
    );
  }
}
