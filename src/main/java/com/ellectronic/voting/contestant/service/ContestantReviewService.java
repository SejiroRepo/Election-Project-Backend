package com.ellectronic.voting.contestant.service;

import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.ContestantApplicationStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;

import java.util.UUID;

@Service
public class ContestantReviewService {

  private final ContestantApplicationRepository contestantApplicationRepository;
  private final RoleRepository roleRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final ApplicationEventPublisher eventPublisher;

  public ContestantReviewService(
    ContestantApplicationRepository contestantApplicationRepository,
    RoleRepository roleRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService
  ) {
    this.contestantApplicationRepository = contestantApplicationRepository;
    this.roleRepository = roleRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.eventPublisher = null;
  }

  @Autowired
  public ContestantReviewService(
    ContestantApplicationRepository contestantApplicationRepository,
    RoleRepository roleRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    ApplicationEventPublisher eventPublisher
  ) {
    this.contestantApplicationRepository = contestantApplicationRepository;
    this.roleRepository = roleRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public ContestantApplicationResponse approve(UUID contestantId) {
    User reviewer = currentUserService.requireAuthenticatedUser();
    ContestantApplication application = requirePendingApplication(contestantId);
    User student = application.getUser();
    if (student == null) {
      throw new ResourceNotFoundException("The associated student account was not found.");
    }

    if (student.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new BusinessRuleException("The associated student account must be ACTIVE before a contestant application can be approved.");
    }

    application.approve(reviewer);
    assignContestantRole(student);
    ContestantApplication saved = contestantApplicationRepository.save(application);

    adminAuditService.record(
      reviewer,
      AuditAction.CONTESTANT_APPROVE,
      AdminAuditService.CONTESTANT_APPLICATION,
      saved.getId(),
      null
    );
    publishContestantEvent(
      student,
      saved,
      NotificationType.CONTESTANT_APPLICATION_APPROVED,
      "Your contestant application was approved."
    );

    return ContestantApplicationResponse.from(saved);
  }

  @Transactional
  public ContestantApplicationResponse reject(UUID contestantId, ReviewDecisionRequest request) {
    User reviewer = currentUserService.requireAuthenticatedUser();
    ContestantApplication application = requirePendingApplication(contestantId);
    String reason = request == null ? null : blankToNull(request.reason());

    application.reject(reviewer, reason);
    ContestantApplication saved = contestantApplicationRepository.save(application);

    adminAuditService.record(
      reviewer,
      AuditAction.CONTESTANT_REJECT,
      AdminAuditService.CONTESTANT_APPLICATION,
      saved.getId(),
      reason
    );
    publishContestantEvent(
      saved.getUser(),
      saved,
      NotificationType.CONTESTANT_APPLICATION_REJECTED,
      "Your contestant application was rejected."
    );

    return ContestantApplicationResponse.from(saved);
  }

  private void publishContestantEvent(
    User student,
    ContestantApplication application,
    NotificationType type,
    String message
  ) {
    if (eventPublisher != null && student != null) {
      eventPublisher.publishEvent(new NotificationRequestedEvent(
        student.getId(),
        type == NotificationType.CONTESTANT_APPLICATION_APPROVED
          ? "Contestant application approved"
          : "Contestant application rejected",
        message,
        type,
        "CONTESTANT_APPLICATION",
        application.getId(),
        type.name() + ":" + application.getId()
      ));
    }
  }

  private ContestantApplication requirePendingApplication(UUID contestantId) {
    ContestantApplication application = contestantApplicationRepository.findByIdForUpdate(contestantId)
      .orElseThrow(() -> new ResourceNotFoundException("Contestant application was not found."));

    if (application.getStatus() != ContestantApplicationStatus.PENDING) {
      throw new ConflictException("Only pending contestant applications can be reviewed.");
    }
    return application;
  }

  private void assignContestantRole(User student) {
    if (student.hasRole(RoleName.CONTESTANT)) {
      return;
    }
    Role contestantRole = roleRepository.findByName(RoleName.CONTESTANT)
      .orElseThrow(() -> new IllegalStateException("CONTESTANT role has not been initialized"));
    student.addRole(contestantRole);
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}