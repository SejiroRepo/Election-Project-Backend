package com.ellectronic.voting.auth.controller;

import com.ellectronic.voting.auth.dto.ForgotPasswordRequest;
import com.ellectronic.voting.auth.dto.ResetPasswordRequest;
import com.ellectronic.voting.auth.service.PasswordRecoveryService;
import com.ellectronic.voting.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class PasswordRecoveryController {

  private final PasswordRecoveryService passwordRecoveryService;

  public PasswordRecoveryController(PasswordRecoveryService passwordRecoveryService) {
    this.passwordRecoveryService = passwordRecoveryService;
  }

  @PostMapping("/forgot-password")
  public ResponseEntity<ApiResponse<Void>> forgotPassword(
    @Valid @RequestBody ForgotPasswordRequest request
  ) {
    passwordRecoveryService.requestPasswordReset(request);
    return ResponseEntity.ok(ApiResponse.success(PasswordRecoveryService.GENERIC_RESET_REQUEST_MESSAGE));
  }

  @PostMapping("/reset-password")
  public ResponseEntity<ApiResponse<Void>> resetPassword(
    @Valid @RequestBody ResetPasswordRequest request
  ) {
    passwordRecoveryService.resetPassword(request);
    return ResponseEntity.ok(ApiResponse.success("Password has been reset successfully."));
  }
}
