package com.ellectronic.voting.audit.service;

import com.ellectronic.voting.audit.entity.AdminAuditLog;
import com.ellectronic.voting.audit.repository.AdminAuditLogRepository;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AuditAction;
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

  public AdminAuditService(AdminAuditLogRepository auditLogRepository) {
    this.auditLogRepository = auditLogRepository;
  }

  @Transactional
  public AdminAuditLog record(
    User actor,
    AuditAction action,
    String targetEntityType,
    UUID targetEntityId,
    String reason
  ) {
    return auditLogRepository.save(new AdminAuditLog(
      actor,
      action,
      targetEntityType,
      targetEntityId,
      reason
    ));
  }
}