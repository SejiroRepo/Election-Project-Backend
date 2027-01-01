package com.ellectronic.voting.auth.oauth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OAuthCodeExchangeRequest(
  @NotBlank
  @Size(max = 128)
  String code
) {
}
