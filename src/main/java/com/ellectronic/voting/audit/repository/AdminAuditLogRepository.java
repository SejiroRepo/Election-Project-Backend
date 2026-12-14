package com.ellectronic.voting.audit.repository;

import com.ellectronic.voting.audit.entity.AdminAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, UUID> {

  List<AdminAuditLog> findByTargetEntityIdOrderByOccurredAtDesc(UUID targetEntityId);
}