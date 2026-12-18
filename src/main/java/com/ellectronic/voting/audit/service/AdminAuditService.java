package com.ellectronic.voting.audit.service;

import com.ellectronic.voting.audit.entity.AdminAuditLog;
import com.ellectronic.voting.audit.repository.AdminAuditLogRepository;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.audit.dto.AdminAuditLogResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import com.ellectronic.voting.dashboard.event.DashboardCacheChangedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdminAuditService {

  public static final String ELECTION_CATEGORY = "ELECTION_CATEGORY";
  public static final String USER = "USER";
  public static final String CONTESTANT_APPLICATION = "CONTESTANT_APPLICATION";
  public static final String ELECTION = "ELECTION";
  public static final String ELECTION_RESULT = "ELECTION_RESULT";

  private final AdminAuditLogRepository auditLogRepository;
  private final ApplicationEventPublisher eventPublisher;

  public AdminAuditService(AdminAuditLogRepository auditLogRepository) {
    this.auditLogRepository = auditLogRepository;
    this.eventPublisher = null;
  }

  @Autowired
  public AdminAuditService(
    AdminAuditLogRepository auditLogRepository,
    ApplicationEventPublisher eventPublisher
  ) {
    this.auditLogRepository = auditLogRepository;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public AdminAuditLog record(
    User actor,
    AuditAction action,
    String targetEntityType,
    UUID targetEntityId,
    String reason
  ) {
    AdminAuditLog saved = auditLogRepository.save(new AdminAuditLog(
      actor,
      action,
      targetEntityType,
      targetEntityId,
      reason
    ));
    publishCacheChange(null);
    return saved;
  }

  public AdminAuditLog record(
    User actor,
    AuditAction action,
    String targetEntityType,
    UUID targetEntityId,
    String reason,
    AuditOutcome outcome,
    String safeMetadata
  ) {
    AdminAuditLog saved = auditLogRepository.save(new AdminAuditLog(
      actor,
      action,
      targetEntityType,
      targetEntityId,
      reason,
      outcome,
      safeMetadata
    ));
    publishCacheChange(null);
    return saved;
  }

  private void publishCacheChange(UUID affectedStudentId) {
    if (eventPublisher != null) {
      eventPublisher.publishEvent(new DashboardCacheChangedEvent(affectedStudentId, false));
    }
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminAuditLogResponse> search(
    UUID actorId,
    AuditAction action,
    String resourceType,
    LocalDateTime from,
    LocalDateTime to,
    AuditOutcome outcome,
    Integer page,
    Integer size
  ) {
    int resolvedPage = page == null || page < 0 ? 0 : page;
    int resolvedSize = size == null || size < 1 ? 20 : Math.min(size, 50);
    var result = auditLogRepository.search(
      actorId,
      action,
      resourceType,
      from,
      to,
      outcome,
      PageRequest.of(resolvedPage, resolvedSize, Sort.by(Sort.Direction.DESC, "occurredAt"))
    );
    return new PageResponse<>(
      result.getContent().stream().map(AdminAuditLogResponse::from).toList(),
      result.getNumber(),
      result.getSize(),
      result.getTotalElements(),
      result.getTotalPages()
    );
  }
}