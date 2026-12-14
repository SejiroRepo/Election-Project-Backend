package com.ellectronic.voting.admin.dto;

import com.ellectronic.voting.student.entity.StudentVerificationDocument;

import java.time.LocalDateTime;
import java.util.UUID;

public record StudentVerificationMetadataResponse(
  UUID documentId,
  String contentType,
  long fileSize,
  LocalDateTime uploadedAt
) {

  public static StudentVerificationMetadataResponse from(StudentVerificationDocument document) {
    if (document == null) {
      return null;
    }
    return new StudentVerificationMetadataResponse(
      document.getId(),
      document.getContentType(),
      document.getFileSize(),
      document.getUploadedAt()
    );
  }
}