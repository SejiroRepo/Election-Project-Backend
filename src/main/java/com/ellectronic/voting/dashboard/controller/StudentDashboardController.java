package com.ellectronic.voting.dashboard.controller;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.dashboard.dto.StudentDashboardResponse;
import com.ellectronic.voting.dashboard.service.DashboardFacade;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/dashboard")
public class StudentDashboardController {

  private final DashboardFacade dashboardFacade;
  private final CurrentUserService currentUserService;

  public StudentDashboardController(
    DashboardFacade dashboardFacade,
    CurrentUserService currentUserService
  ) {
    this.dashboardFacade = dashboardFacade;
    this.currentUserService = currentUserService;
  }

  @GetMapping
  @PreAuthorize("hasRole('STUDENT') and hasAuthority('DASHBOARD_VIEW')")
  public ResponseEntity<ApiResponse<StudentDashboardResponse>> get() {
    User student = currentUserService.requireAuthenticatedUser();
    return ResponseEntity.ok(ApiResponse.success(
      "Student dashboard retrieved successfully",
      dashboardFacade.studentDashboard(student.getId())
    ));
  }
}
