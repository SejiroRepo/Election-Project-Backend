package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.election.dto.ElectionCategoryResponse;
import com.ellectronic.voting.election.service.ElectionCategoryService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/election-categories")
public class ElectionCategoryController {

  private final ElectionCategoryService electionCategoryService;

  public ElectionCategoryController(ElectionCategoryService electionCategoryService) {
    this.electionCategoryService = electionCategoryService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.ELECTION_CATEGORY_VIEW)
  public ResponseEntity<ApiResponse<List<ElectionCategoryResponse>>> list() {
    return ResponseEntity.ok(
      ApiResponse.success("Election categories retrieved successfully", electionCategoryService.list())
    );
  }
}