package com.ellectronic.voting.reporting.dto;

public record ReportExportPayload(
  String filename,
  String contentType,
  byte[] content
) {
}
