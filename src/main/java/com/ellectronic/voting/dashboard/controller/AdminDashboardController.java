package com.ellectronic.voting.dashboard.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.dashboard.dto.AdminDashboardResponse;
import com.ellectronic.voting.dashboard.service.DashboardFacade;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

  private final DashboardFacade dashboardFacade;

  public AdminDashboardController(DashboardFacade dashboardFacade) {
    this.dashboardFacade = dashboardFacade;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('DASHBOARD_VIEW')")
  public ResponseEntity<ApiResponse<AdminDashboardResponse>> get() {
    return ResponseEntity.ok(ApiResponse.success(
      "Admin dashboard retrieved successfully",
      dashboardFacade.adminDashboard()
    ));
  }
}
