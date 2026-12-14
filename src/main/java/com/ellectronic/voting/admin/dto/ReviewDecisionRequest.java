package com.ellectronic.voting.admin.dto;

import jakarta.validation.constraints.Size;

public record ReviewDecisionRequest(

  @Size(max = 500, message = "Reason must not exceed 500 characters")
  String reason
) {
}