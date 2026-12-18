package com.ellectronic.voting.audit.repository;

import com.ellectronic.voting.audit.entity.AdminAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;

import java.time.LocalDateTime;

import java.util.List;
import java.util.UUID;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, UUID> {

  List<AdminAuditLog> findByTargetEntityIdOrderByOccurredAtDesc(UUID targetEntityId);

  @EntityGraph(attributePaths = "actor")
  @Query("""
    select a
    from AdminAuditLog a
    where (:actorId is null or a.actor.id = :actorId)
      and (:action is null or a.action = :action)
      and (:resourceType is null or a.targetEntityType = :resourceType)
      and (:from is null or a.occurredAt >= :from)
      and (:to is null or a.occurredAt <= :to)
      and (:outcome is null or a.outcome = :outcome)
    """)
  Page<AdminAuditLog> search(
    @Param("actorId") UUID actorId,
    @Param("action") AuditAction action,
    @Param("resourceType") String resourceType,
    @Param("from") LocalDateTime from,
    @Param("to") LocalDateTime to,
    @Param("outcome") AuditOutcome outcome,
    Pageable pageable
  );

  @EntityGraph(attributePaths = "actor")
  List<AdminAuditLog> findTop5ByOrderByOccurredAtDesc();
}