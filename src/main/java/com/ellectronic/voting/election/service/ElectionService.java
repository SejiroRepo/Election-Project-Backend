package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.election.dto.CreateElectionRequest;
import com.ellectronic.voting.election.dto.ElectionResponse;
import com.ellectronic.voting.election.dto.ElectionSummaryResponse;
import com.ellectronic.voting.election.dto.UpdateElectionRequest;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.enums.ElectionStatus;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.election.support.ElectionPageRequests;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import com.ellectronic.voting.notification.enums.NotificationType;
import com.ellectronic.voting.notification.event.ElectionAnnouncementEvent;
import com.ellectronic.voting.dashboard.event.DashboardCacheChangedEvent;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class ElectionService {

  private final ElectionRepository electionRepository;
  private final ElectionCategoryRepository electionCategoryRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final Clock clock;
  private final ApplicationEventPublisher eventPublisher;

  public ElectionService(
    ElectionRepository electionRepository,
    ElectionCategoryRepository electionCategoryRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock
  ) {
    this.electionRepository = electionRepository;
    this.electionCategoryRepository = electionCategoryRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
    this.eventPublisher = null;
  }

  @Autowired
  public ElectionService(
    ElectionRepository electionRepository,
    ElectionCategoryRepository electionCategoryRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock,
    ApplicationEventPublisher eventPublisher
  ) {
    this.electionRepository = electionRepository;
    this.electionCategoryRepository = electionCategoryRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public ElectionResponse create(CreateElectionRequest request) {
    validateDates(request.startDate(), request.endDate());
    Set<ElectionCategory> categories = resolveCategories(request.categoryIds());
    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);

    Election election = electionRepository.save(new Election(
      request.title().trim(),
      request.description(),
      request.startDate(),
      request.endDate(),
      administrator,
      categories,
      now
    ));
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_CREATE,
      AdminAuditService.ELECTION,
      election.getId(),
      null
    );
    if (eventPublisher != null) {
      eventPublisher.publishEvent(new DashboardCacheChangedEvent(null, true));
    }
    return ElectionResponse.from(election);
  }

  @Transactional(readOnly = true)
  public PageResponse<ElectionSummaryResponse> list(
    Integer page,
    Integer size,
    ElectionStatus status,
    String sortBy,
    String direction
  ) {
    User currentUser = currentUserService.requireAuthenticatedUser();
    Pageable pageable = ElectionPageRequests.of(page, size, sortBy, direction);
    Page<Election> elections;

    if (canManageDrafts(currentUser)) {
      elections = status == null
        ? electionRepository.findAll(pageable)
        : electionRepository.findAllByStatus(status, pageable);
    } else {
      elections = status == null
        ? electionRepository.findVisible(pageable)
        : electionRepository.findVisibleByStatus(status, pageable);
    }

    Page<ElectionSummaryResponse> response = elections.map(ElectionSummaryResponse::from);
    return PageResponse.from(response);
  }

  @Transactional(readOnly = true)
  public ElectionResponse get(UUID electionId) {
    Election election = electionRepository.findById(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    User currentUser = currentUserService.requireAuthenticatedUser();
    if (election.getStatus() == ElectionStatus.DRAFT && !canManageDrafts(currentUser)) {
      throw new ResourceNotFoundException("Election not found.");
    }
    return ElectionResponse.from(election);
  }

  @Transactional
  public ElectionResponse update(UUID electionId, UpdateElectionRequest request) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));

    if (election.getStatus() != ElectionStatus.DRAFT
      && election.getStatus() != ElectionStatus.PUBLISHED) {
      throw new ConflictException("Only draft or published elections can be updated.");
    }

    if (request.title() != null) {
      if (request.title().isBlank()) {
        throw new BusinessRuleException("Election title is required.");
      }
      if (request.title().trim().length() > 150) {
        throw new BusinessRuleException("Election title must not exceed 150 characters.");
      }
    }

    LocalDateTime startDate = request.startDate() != null
      ? request.startDate()
      : election.getStartDate();
    LocalDateTime endDate = request.endDate() != null
      ? request.endDate()
      : election.getEndDate();
    validateDates(startDate, endDate);

    Set<ElectionCategory> categories = request.categoryIds() == null
      ? null
      : resolveCategories(request.categoryIds());
    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);

    election.update(
      request.title() == null ? null : request.title().trim(),
      request.description(),
      request.startDate(),
      request.endDate(),
      categories,
      administrator,
      now
    );
    Election saved = electionRepository.save(election);
    adminAuditService.record(
      administrator,
      AuditAction.ELECTION_UPDATE,
      AdminAuditService.ELECTION,
      saved.getId(),
      null
    );
    if (eventPublisher != null) {
      eventPublisher.publishEvent(new DashboardCacheChangedEvent(null, true));
    }
    return ElectionResponse.from(saved);
  }

  @Transactional
  public ElectionResponse publish(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    if (election.getStatus() != ElectionStatus.DRAFT) {
      throw new ConflictException("Only draft elections can be published.");
    }
    if (election.getCategories() == null || election.getCategories().isEmpty()) {
      throw new BusinessRuleException("Election must have at least one category.");
    }
    LocalDateTime now = LocalDateTime.now(clock);
    if (!election.getStartDate().isAfter(now)) {
      throw new BusinessRuleException("Election start date must be in the future.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    election.publish(administrator, now);
    adminAuditService.record(administrator, AuditAction.ELECTION_PUBLISH, AdminAuditService.ELECTION, electionId, null);
    Election saved = electionRepository.save(election);
    publishElectionEvent(
      saved,
      "Election published",
      "The election \"" + saved.getTitle() + "\" has been published.",
      NotificationType.ELECTION_PUBLISHED
    );
    return ElectionResponse.from(saved);
  }

  @Transactional
  public ElectionResponse open(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    if (election.getStatus() != ElectionStatus.PUBLISHED) {
      throw new ConflictException("Only published elections can be opened.");
    }
    LocalDateTime now = LocalDateTime.now(clock);
    if (now.isBefore(election.getStartDate())) {
      throw new BusinessRuleException("Election cannot be opened before its start date.");
    }
    if (!now.isBefore(election.getEndDate())) {
      throw new BusinessRuleException("Election cannot be opened after its end date.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    election.open(administrator, now);
    adminAuditService.record(administrator, AuditAction.ELECTION_OPEN, AdminAuditService.ELECTION, electionId, null);
    Election saved = electionRepository.save(election);
    publishElectionEvent(
      saved,
      "Voting opened",
      "Voting is now open for the election \"" + saved.getTitle() + "\".",
      NotificationType.ELECTION_VOTING_OPENED
    );
    return ElectionResponse.from(saved);
  }

  @Transactional
  public ElectionResponse close(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    if (election.getStatus() != ElectionStatus.ONGOING) {
      throw new ConflictException("Only ongoing elections can be closed.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);
    election.close(administrator, now);
    adminAuditService.record(administrator, AuditAction.ELECTION_CLOSE, AdminAuditService.ELECTION, electionId, null);
    Election saved = electionRepository.save(election);
    publishElectionEvent(
      saved,
      "Voting closed",
      "Voting has closed for the election \"" + saved.getTitle() + "\".",
      NotificationType.ELECTION_VOTING_CLOSED
    );
    return ElectionResponse.from(saved);
  }

  @Transactional
  public ElectionResponse cancel(UUID electionId) {
    Election election = electionRepository.findByIdForUpdate(electionId)
      .orElseThrow(() -> new ResourceNotFoundException("Election not found."));
    if (election.getStatus() == ElectionStatus.COMPLETED
      || election.getStatus() == ElectionStatus.CANCELLED) {
      throw new ConflictException("A completed or cancelled election cannot be cancelled.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);
    election.cancel(administrator, now);
    adminAuditService.record(administrator, AuditAction.ELECTION_CANCEL, AdminAuditService.ELECTION, electionId, null);
    return ElectionResponse.from(electionRepository.save(election));
  }

  private void publishElectionEvent(
    Election election,
    String title,
    String message,
    NotificationType type
  ) {
    if (eventPublisher != null) {
      eventPublisher.publishEvent(new ElectionAnnouncementEvent(
        election.getId(),
        title,
        message,
        type,
        type.name() + ":" + election.getId()
      ));
    }
  }

  private Set<ElectionCategory> resolveCategories(Set<UUID> categoryIds) {
    if (categoryIds == null || categoryIds.isEmpty()) {
      throw new BusinessRuleException("At least one election category is required.");
    }
    Set<ElectionCategory> categories = new HashSet<>(
      electionCategoryRepository.findAllById(categoryIds)
    );
    if (categories.size() != categoryIds.size()) {
      throw new ResourceNotFoundException("One or more election categories were not found.");
    }
    return categories;
  }

  private void validateDates(LocalDateTime startDate, LocalDateTime endDate) {
    if (startDate == null || endDate == null) {
      throw new BusinessRuleException("Start date and end date are required.");
    }
    if (!endDate.isAfter(startDate)) {
      throw new BusinessRuleException("End date must be after start date.");
    }
  }

  private boolean canManageDrafts(User user) {
    return user.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN);
  }
}
