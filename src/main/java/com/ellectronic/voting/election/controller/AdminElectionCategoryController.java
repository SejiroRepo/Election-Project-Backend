package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.CreateElectionCategoryRequest;
import com.ellectronic.voting.election.dto.ElectionCategoryResponse;
import com.ellectronic.voting.election.service.ElectionCategoryService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/election-categories")
public class AdminElectionCategoryController {

  private final ElectionCategoryService electionCategoryService;

  public AdminElectionCategoryController(ElectionCategoryService electionCategoryService) {
    this.electionCategoryService = electionCategoryService;
  }

  @PostMapping
  @PreAuthorize(AdminAuthorizations.ELECTION_CATEGORY_CREATE)
  public ResponseEntity<ApiResponse<ElectionCategoryResponse>> create(
    @Valid @RequestBody CreateElectionCategoryRequest request
  ) {
    ElectionCategoryResponse response = electionCategoryService.create(request);
    return ResponseEntity
      .status(HttpStatus.CREATED)
      .body(ApiResponse.success("Election category created successfully", response));
  }
}