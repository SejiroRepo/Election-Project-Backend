package com.ellectronic.voting.system.controller;

import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import com.ellectronic.voting.system.dto.SystemSettingResponse;
import com.ellectronic.voting.system.dto.UpdateSystemSettingRequest;
import com.ellectronic.voting.system.service.SystemSettingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/system-settings")
public class AdminSystemSettingController {

  private final SystemSettingService systemSettingService;

  public AdminSystemSettingController(SystemSettingService systemSettingService) {
    this.systemSettingService = systemSettingService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.SYSTEM_MANAGE)
  public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> list() {
    return ResponseEntity.ok(ApiResponse.success(
      "System settings retrieved successfully",
      systemSettingService.listAll()
    ));
  }

  @GetMapping("/{key}")
  @PreAuthorize(AdminAuthorizations.SYSTEM_MANAGE)
  public ResponseEntity<ApiResponse<SystemSettingResponse>> get(@PathVariable String key) {
    return ResponseEntity.ok(ApiResponse.success(
      "System setting retrieved successfully",
      systemSettingService.getByKey(key)
    ));
  }

  @PutMapping("/{key}")
  @PreAuthorize(AdminAuthorizations.SYSTEM_MANAGE)
  public ResponseEntity<ApiResponse<SystemSettingResponse>> update(
    @PathVariable String key,
    @Valid @RequestBody UpdateSystemSettingRequest request
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "System setting updated successfully",
      systemSettingService.update(key, request)
    ));
  }
}
