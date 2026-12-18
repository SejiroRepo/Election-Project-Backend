package com.ellectronic.voting.audit.controller;

import com.ellectronic.voting.audit.dto.AdminAuditLogResponse;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/audit-logs")
public class AdminAuditLogController {

  private final AdminAuditService adminAuditService;

  public AdminAuditLogController(AdminAuditService adminAuditService) {
    this.adminAuditService = adminAuditService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.AUDIT_LOG_VIEW)
  public ResponseEntity<ApiResponse<PageResponse<AdminAuditLogResponse>>> search(
    @RequestParam(required = false) UUID actorId,
    @RequestParam(required = false) AuditAction action,
    @RequestParam(required = false) String resourceType,
    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
    @RequestParam(required = false) AuditOutcome outcome,
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Audit logs retrieved successfully",
      adminAuditService.search(actorId, action, resourceType, from, to, outcome, page, size)
    ));
  }
}
