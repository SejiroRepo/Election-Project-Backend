package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AdminContestantCreationRequest;
import com.ellectronic.voting.admin.dto.AdminContestantCreationResponse;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ConflictException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdminContestantCreationService {

  private final UserRepository userRepository;
  private final ElectionCategoryRepository electionCategoryRepository;
  private final ContestantApplicationRepository contestantApplicationRepository;
  private final RoleRepository roleRepository;
  private final CurrentUserService currentUserService;

  public AdminContestantCreationService(
    UserRepository userRepository,
    ElectionCategoryRepository electionCategoryRepository,
    ContestantApplicationRepository contestantApplicationRepository,
    RoleRepository roleRepository,
    CurrentUserService currentUserService
  ) {
    this.userRepository = userRepository;
    this.electionCategoryRepository = electionCategoryRepository;
    this.contestantApplicationRepository = contestantApplicationRepository;
    this.roleRepository = roleRepository;
    this.currentUserService = currentUserService;
  }

  @Transactional
  public AdminContestantCreationResponse create(UUID studentId, AdminContestantCreationRequest request) {
    User administrator = currentUserService.requireAuthenticatedUser();
    User student = userRepository.findByIdForUpdate(studentId)
      .orElseThrow(() -> new ResourceNotFoundException("Student was not found."));

    if (!student.hasRole(RoleName.STUDENT) || student.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
      throw new BusinessRuleException("The selected account is not a student.");
    }
    if (student.getAccountStatus() != AccountStatus.ACTIVE) {
      throw new BusinessRuleException("Only ACTIVE student accounts can receive contestant applications.");
    }
    if (contestantApplicationRepository.findByUserId(student.getId()).isPresent()) {
      throw new ConflictException("A contestant application already exists for this student.");
    }

    ElectionCategory category = electionCategoryRepository.findById(request.categoryId())
      .orElseThrow(() -> new ResourceNotFoundException("Election category was not found."));

    boolean roleAssigned = false;
    if (!student.hasRole(RoleName.CONTESTANT)) {
      Role contestantRole = roleRepository.findByName(RoleName.CONTESTANT)
        .orElseThrow(() -> new IllegalStateException("CONTESTANT role has not been initialized"));
      student.addRole(contestantRole);
      roleAssigned = true;
    }

    ContestantApplication application = new ContestantApplication(student, category);
    application.approve(administrator);

    try {
      ContestantApplication saved = contestantApplicationRepository.saveAndFlush(application);
      userRepository.saveAndFlush(student);
      return AdminContestantCreationResponse.from(saved, roleAssigned);
    } catch (DataIntegrityViolationException exception) {
      throw new ConflictException("A contestant application already exists for this student.");
    }
  }
}
