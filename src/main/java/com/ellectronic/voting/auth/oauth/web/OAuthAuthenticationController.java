package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.dto.LoginResponse;
import com.ellectronic.voting.auth.oauth.dto.OAuthCodeExchangeRequest;
import com.ellectronic.voting.auth.oauth.service.OAuthHandoffService;
import com.ellectronic.voting.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/oauth2")
public class OAuthAuthenticationController {

  private final OAuthHandoffService handoffService;

  public OAuthAuthenticationController(OAuthHandoffService handoffService) {
    this.handoffService = handoffService;
  }

  @PostMapping("/exchange")
  public ResponseEntity<ApiResponse<LoginResponse>> exchange(
    @Valid @RequestBody OAuthCodeExchangeRequest request
  ) {
    LoginResponse response = handoffService.exchange(request.code());
    return ResponseEntity.ok(ApiResponse.success("Login successful", response));
  }
}
