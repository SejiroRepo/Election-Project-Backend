package com.ellectronic.voting.admin.controller;

import com.ellectronic.voting.admin.dto.AccountReviewResponse;
import com.ellectronic.voting.admin.dto.AdminUserDetailResponse;
import com.ellectronic.voting.admin.dto.AdminUserSummaryResponse;
import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.admin.service.AdminUserQueryService;
import com.ellectronic.voting.admin.service.StudentAccountReviewService;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

  private final StudentAccountReviewService studentAccountReviewService;
  private final AdminUserQueryService adminUserQueryService;

  public AdminUserController(
    StudentAccountReviewService studentAccountReviewService,
    AdminUserQueryService adminUserQueryService
  ) {
    this.studentAccountReviewService = studentAccountReviewService;
    this.adminUserQueryService = adminUserQueryService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.STUDENT_VIEW)
  public ResponseEntity<ApiResponse<PageResponse<AdminUserSummaryResponse>>> list(
    @RequestParam(required = false) AccountStatus status,
    @RequestParam(required = false) String search,
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    @RequestParam(required = false) String sortBy,
    @RequestParam(required = false) String direction
  ) {
    PageResponse<AdminUserSummaryResponse> response = adminUserQueryService.listStudents(
      status,
      search,
      page,
      size,
      sortBy,
      direction
    );
    return ResponseEntity.ok(ApiResponse.success("Registered students retrieved successfully", response));
  }

  @GetMapping("/{userId}")
  @PreAuthorize(AdminAuthorizations.STUDENT_VIEW)
  public ResponseEntity<ApiResponse<AdminUserDetailResponse>> get(@PathVariable UUID userId) {
    return ResponseEntity.ok(
      ApiResponse.success("User retrieved successfully", adminUserQueryService.getStudent(userId))
    );
  }

  @PatchMapping("/{userId}/approve")
  @PreAuthorize(AdminAuthorizations.STUDENT_APPROVE)
  public ResponseEntity<ApiResponse<AccountReviewResponse>> approve(@PathVariable UUID userId) {
    return ResponseEntity.ok(
      ApiResponse.success("Student registration approved", studentAccountReviewService.approve(userId))
    );
  }

  @PatchMapping("/{userId}/reject")
  @PreAuthorize(AdminAuthorizations.STUDENT_REJECT)
  public ResponseEntity<ApiResponse<AccountReviewResponse>> reject(
    @PathVariable UUID userId,
    @Valid @RequestBody(required = false) ReviewDecisionRequest request
  ) {
    return ResponseEntity.ok(
      ApiResponse.success("Student registration rejected", studentAccountReviewService.reject(userId, request))
    );
  }
}