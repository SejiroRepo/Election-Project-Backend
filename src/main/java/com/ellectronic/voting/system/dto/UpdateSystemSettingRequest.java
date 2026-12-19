package com.ellectronic.voting.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSystemSettingRequest(
  @NotBlank(message = "Setting value is required")
  @Size(max = 500, message = "Setting value must not exceed 500 characters")
  String value
) {
}
