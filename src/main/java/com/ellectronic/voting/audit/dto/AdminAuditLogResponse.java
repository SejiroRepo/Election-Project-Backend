package com.ellectronic.voting.audit.dto;

import com.ellectronic.voting.audit.entity.AdminAuditLog;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;

import java.time.LocalDateTime;
import java.util.UUID;

public record AdminAuditLogResponse(
  UUID id,
  UUID actorId,
  String actorName,
  AuditAction action,
  String targetResourceType,
  UUID targetResourceId,
  AuditOutcome outcome,
  String metadata,
  LocalDateTime occurredAt
) {
  public static AdminAuditLogResponse from(AdminAuditLog log) {
    return new AdminAuditLogResponse(
      log.getId(),
      log.getActor().getId(),
      (log.getActor().getFirstName() + " " + log.getActor().getLastName()).trim(),
      log.getAction(),
      log.getTargetEntityType(),
      log.getTargetEntityId(),
      log.getOutcome(),
      log.getSafeMetadata() == null ? log.getReason() : log.getSafeMetadata(),
      log.getOccurredAt()
    );
  }
}
