package com.ellectronic.voting.admin.service;

import com.ellectronic.voting.admin.dto.AdminUserDetailResponse;
import com.ellectronic.voting.admin.dto.AdminUserSummaryResponse;
import com.ellectronic.voting.admin.support.AdminPageRequests;
import com.ellectronic.voting.admin.support.UserSpecifications;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.contestant.dto.ContestantApplicationResponse;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.student.entity.StudentVerificationDocument;
import com.ellectronic.voting.student.repository.StudentVerificationDocumentRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdminUserQueryService {

  private final UserRepository userRepository;
  private final StudentVerificationDocumentRepository documentRepository;
  private final ContestantApplicationRepository contestantApplicationRepository;

  public AdminUserQueryService(
    UserRepository userRepository,
    StudentVerificationDocumentRepository documentRepository,
    ContestantApplicationRepository contestantApplicationRepository
  ) {
    this.userRepository = userRepository;
    this.documentRepository = documentRepository;
    this.contestantApplicationRepository = contestantApplicationRepository;
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminUserSummaryResponse> listStudents(
    AccountStatus status,
    Integer page,
    Integer size,
    String sortBy,
    String direction
  ) {
    return listStudents(status, null, page, size, sortBy, direction);
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminUserSummaryResponse> listStudents(
    AccountStatus status,
    String search,
    Integer page,
    Integer size,
    String sortBy,
    String direction
  ) {
    Page<AdminUserSummaryResponse> results = userRepository
      .findAll(
        UserSpecifications.registeredStudents(status, search),
        AdminPageRequests.of(page, size, sortBy, direction)
      )
      .map(AdminUserSummaryResponse::from);
    return PageResponse.from(results);
  }

  @Transactional(readOnly = true)
  public AdminUserDetailResponse getStudent(UUID userId) {
    User user = userRepository.findById(userId)
      .orElseThrow(() -> new ResourceNotFoundException("User was not found."));

    if (!user.hasRole(RoleName.STUDENT) || user.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
      throw new ResourceNotFoundException("User was not found.");
    }

    StudentVerificationDocument document = documentRepository.findByUserId(userId).orElse(null);
    ContestantApplicationResponse contestantApplication = contestantApplicationRepository.findByUserId(userId)
      .map(ContestantApplicationResponse::from)
      .orElse(null);

    return AdminUserDetailResponse.from(user, document, contestantApplication);
  }
}