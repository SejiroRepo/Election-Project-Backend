package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AccountReviewResponse;
import com.ellectronic.voting.admin.dto.ReviewDecisionRequest;
import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StudentAccountReviewService {

  private final UserRepository userRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final ApplicationEventPublisher eventPublisher;

  public StudentAccountReviewService(
    UserRepository userRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService
  ) {
    this.userRepository = userRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.eventPublisher = null;
  }

  @Autowired
  public StudentAccountReviewService(
    UserRepository userRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    ApplicationEventPublisher eventPublisher
  ) {
    this.userRepository = userRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public AccountReviewResponse approve(UUID userId) {
    return review(userId, AccountStatus.ACTIVE, AuditAction.STUDENT_APPROVE, null);
  }

  @Transactional
  public AccountReviewResponse reject(UUID userId, ReviewDecisionRequest request) {
    String reason = request == null ? null : blankToNull(request.reason());
    return review(userId, AccountStatus.REJECTED, AuditAction.STUDENT_REJECT, reason);
  }

  private AccountReviewResponse review(
    UUID userId,
    AccountStatus targetStatus,
    AuditAction action,
    String reason
  ) {
    User reviewer = currentUserService.requireAuthenticatedUser();
    User student = userRepository.findByIdForUpdate(userId)
      .orElseThrow(() -> new ResourceNotFoundException("User was not found."));

    assertEligibleStudent(student);

    if (student.getAccountStatus() != AccountStatus.PENDING) {
      throw new ConflictException("Only pending student registrations can be reviewed.");
    }

    student.setAccountStatus(targetStatus);
    User saved = userRepository.save(student);

    adminAuditService.record(
      reviewer,
      action,
      AdminAuditService.USER,
      saved.getId(),
      reason
    );

    if (eventPublisher != null) {
      NotificationType type = targetStatus == AccountStatus.ACTIVE
        ? NotificationType.STUDENT_ACCOUNT_APPROVED
        : NotificationType.STUDENT_ACCOUNT_REJECTED;
      eventPublisher.publishEvent(new NotificationRequestedEvent(
        saved.getId(),
        targetStatus == AccountStatus.ACTIVE
          ? "Student account approved"
          : "Student account not approved",
        targetStatus == AccountStatus.ACTIVE
          ? "Your student account has been approved."
          : "Your student account registration was rejected.",
        type,
        "USER",
        saved.getId(),
        type.name() + ":" + saved.getId()
      ));
    }

    return AccountReviewResponse.from(saved, reviewer);
  }

  private void assertEligibleStudent(User user) {
    if (user.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
      throw new BusinessRuleException("Administrator accounts cannot be reviewed through student registration.");
    }
    if (!user.hasRole(RoleName.STUDENT)) {
      throw new BusinessRuleException("Only student accounts can be reviewed through this endpoint.");
    }
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}