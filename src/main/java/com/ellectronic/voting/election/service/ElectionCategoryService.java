package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.DuplicateResourceException;
import com.ellectronic.voting.election.dto.CreateElectionCategoryRequest;
import com.ellectronic.voting.election.dto.ElectionCategoryResponse;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.support.CategoryNameNormalizer;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ElectionCategoryService {

  private final ElectionCategoryRepository electionCategoryRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;

  public ElectionCategoryService(
    ElectionCategoryRepository electionCategoryRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService
  ) {
    this.electionCategoryRepository = electionCategoryRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
  }

  @Transactional
  public ElectionCategoryResponse create(CreateElectionCategoryRequest request) {
    String name = CategoryNameNormalizer.normalize(request.name());
    if (name == null || name.isBlank()) {
      throw new BusinessRuleException("Category name is required");
    }

    if (electionCategoryRepository.existsByName(name)) {
      throw new DuplicateResourceException("An election category with this name already exists.");
    }

    User administrator = currentUserService.requireAuthenticatedUser();
    ElectionCategory category = new ElectionCategory(name, administrator);

    try {
      ElectionCategory saved = electionCategoryRepository.saveAndFlush(category);
      adminAuditService.record(
        administrator,
        AuditAction.ELECTION_CATEGORY_CREATE,
        AdminAuditService.ELECTION_CATEGORY,
        saved.getId(),
        null
      );
      return ElectionCategoryResponse.from(saved);
    } catch (DataIntegrityViolationException exception) {
      throw new DuplicateResourceException("An election category with this name already exists.");
    }
  }

  @Transactional(readOnly = true)
  public List<ElectionCategoryResponse> list() {
    return electionCategoryRepository.findAllByOrderByNameAsc()
      .stream()
      .map(ElectionCategoryResponse::from)
      .toList();
  }
}