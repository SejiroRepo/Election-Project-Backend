package com.ellectronic.voting.election.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.DuplicateResourceException;
import com.ellectronic.voting.election.dto.CreateElectionCategoryRequest;
import com.ellectronic.voting.election.dto.ElectionCategoryResponse;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.testsupport.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectionCategoryServiceTest {

  @Mock
  private ElectionCategoryRepository electionCategoryRepository;

  @Mock
  private CurrentUserService currentUserService;

  @Mock
  private AdminAuditService adminAuditService;

  private ElectionCategoryService service;
  private User administrator;

  @BeforeEach
  void setUp() {
    service = new ElectionCategoryService(electionCategoryRepository, currentUserService, adminAuditService);
    administrator = TestUsers.admin(AccountStatus.ACTIVE, "hash", false);
  }

  @Test
  void createsNormalizedCategoryForAuthenticatedAdministrator() {
    when(currentUserService.requireAuthenticatedUser()).thenReturn(administrator);
    when(electionCategoryRepository.existsByName("GOVERNORSHIP")).thenReturn(false);
    when(electionCategoryRepository.saveAndFlush(any(ElectionCategory.class))).thenAnswer(invocation -> {
      ElectionCategory category = invocation.getArgument(0);
      TestUsers.assignField(category, "id", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
      TestUsers.assignField(category, "createdAt", LocalDateTime.of(2026, 1, 1, 10, 0));
      TestUsers.assignField(category, "updatedAt", LocalDateTime.of(2026, 1, 1, 10, 0));
      return category;
    });
    when(adminAuditService.record(any(), any(), any(), any(), any())).thenReturn(null);

    ElectionCategoryResponse response = service.create(new CreateElectionCategoryRequest("  governorship  "));

    ArgumentCaptor<ElectionCategory> captor = ArgumentCaptor.forClass(ElectionCategory.class);
    verify(electionCategoryRepository).saveAndFlush(captor.capture());
    assertThat(captor.getValue().getName()).isEqualTo("GOVERNORSHIP");
    assertThat(captor.getValue().getCreatedBy()).isEqualTo(administrator);
    assertThat(response.id()).isNotNull();
    assertThat(response.createdAt()).isNotNull();
    assertThat(response.updatedAt()).isNotNull();
    assertThat(response.createdBy().id()).isEqualTo(administrator.getId());
    verify(adminAuditService).record(
      eq(administrator),
      eq(AuditAction.ELECTION_CATEGORY_CREATE),
      eq(AdminAuditService.ELECTION_CATEGORY),
      eq(response.id()),
      eq(null)
    );
  }

  @Test
  void rejectsBlankCategoryName() {
    assertThatThrownBy(() -> service.create(new CreateElectionCategoryRequest("   ")))
      .isInstanceOf(BusinessRuleException.class)
      .hasMessageContaining("required");
    verify(electionCategoryRepository, never()).saveAndFlush(any());
  }

  @Test
  void rejectsDuplicateCategory() {
    when(electionCategoryRepository.existsByName("PRESIDENTIAL")).thenReturn(true);

    assertThatThrownBy(() -> service.create(new CreateElectionCategoryRequest("presidential")))
      .isInstanceOf(DuplicateResourceException.class);
    verify(electionCategoryRepository, never()).saveAndFlush(any());
  }

  @Test
  void listsExistingCategories() {
    ElectionCategory category = new ElectionCategory("SENATORIAL", administrator);
    TestUsers.assignField(category, "id", UUID.randomUUID());
    when(electionCategoryRepository.findAllByOrderByNameAsc()).thenReturn(List.of(category));

    List<ElectionCategoryResponse> responses = service.list();

    assertThat(responses).hasSize(1);
    assertThat(responses.getFirst().name()).isEqualTo("SENATORIAL");
  }
}
