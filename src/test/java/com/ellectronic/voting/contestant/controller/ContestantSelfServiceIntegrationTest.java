package com.ellectronic.voting.contestant.controller;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.contestant.entity.ContestantApplication;
import com.ellectronic.voting.contestant.repository.ContestantApplicationRepository;
import com.ellectronic.voting.election.entity.Election;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.entity.ElectionPosition;
import com.ellectronic.voting.election.entity.ElectionPositionCandidate;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.election.repository.ElectionPositionCandidateRepository;
import com.ellectronic.voting.election.repository.ElectionPositionRepository;
import com.ellectronic.voting.election.repository.ElectionRepository;
import com.ellectronic.voting.notification.email.sender.EmailSender;
import com.ellectronic.voting.security.entity.Role;
import com.ellectronic.voting.security.jwt.JwtService;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.CustomUserDetailsService;
import com.ellectronic.voting.security.service.PasswordService;
import com.ellectronic.voting.voting.entity.BallotSelection;
import com.ellectronic.voting.voting.entity.ElectionBallot;
import com.ellectronic.voting.voting.entity.ElectionParticipation;
import com.ellectronic.voting.voting.entity.ElectionResult;
import com.ellectronic.voting.voting.repository.BallotSelectionRepository;
import com.ellectronic.voting.voting.repository.ElectionBallotRepository;
import com.ellectronic.voting.voting.repository.ElectionParticipationRepository;
import com.ellectronic.voting.voting.repository.ElectionResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ContestantSelfServiceIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private RoleRepository roleRepository;
  @Autowired private ElectionCategoryRepository categoryRepository;
  @Autowired private ContestantApplicationRepository applicationRepository;
  @Autowired private ElectionRepository electionRepository;
  @Autowired private ElectionPositionRepository positionRepository;
  @Autowired private ElectionPositionCandidateRepository candidateRepository;
  @Autowired private ElectionBallotRepository ballotRepository;
  @Autowired private BallotSelectionRepository selectionRepository;
  @Autowired private ElectionParticipationRepository participationRepository;
  @Autowired private ElectionResultRepository electionResultRepository;
  @Autowired private PasswordService passwordService;
  @Autowired private JwtService jwtService;
  @Autowired private CustomUserDetailsService userDetailsService;

  @MockitoBean
  private EmailSender emailSender;

  private final JsonMapper jsonMapper = JsonMapper.builder().build();
  private User admin;
  private ElectionCategory category;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
    admin = new User("Admin", "Reviewer", null, "reviewer-" + suffix.toLowerCase() + "@test.local", passwordService.encode("AdminPass123"));
    admin.setAccountStatus(AccountStatus.ACTIVE);
    admin.setPasswordChangeRequired(false);
    admin.addRole(adminRole);
    admin = userRepository.save(admin);

    category = categoryRepository.save(new ElectionCategory("CAT_" + suffix, admin));
  }

  @Test
  void fullContestantLifecyclePreservesStudentRoleAndSecuresDashboard() throws Exception {
    User student = createStudent("STU/A" + randomSuffix(), AccountStatus.ACTIVE);
    String studentToken = jwtFor(student);
    String adminToken = jwtFor(admin);

    // Existing admin login still works
    mockMvc.perform(post("/api/auth/admin-login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"" + admin.getEmail() + "\",\"password\":\"AdminPass123\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

    // Before applying, my-application returns 404
    mockMvc.perform(get("/api/contestants/my-application")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isNotFound());

    // Submit contestant application
    MvcResult applyResult = mockMvc.perform(post("/api/contestants/apply")
        .header("Authorization", "Bearer " + studentToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"electionCategoryId\":\"" + category.getId() + "\"}"))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.data.status").value("PENDING"))
      .andExpect(jsonPath("$.data.userId").value(student.getId().toString()))
      .andExpect(jsonPath("$.data.electionCategory.id").value(category.getId().toString()))
      .andExpect(jsonPath("$.data.submittedAt").isNotEmpty())
      .andReturn();

    JsonNode applyJson = jsonMapper.readTree(applyResult.getResponse().getContentAsString());
    UUID applicationId = UUID.fromString(applyJson.get("data").get("id").asString());

    // Duplicate pending application is rejected
    mockMvc.perform(post("/api/contestants/apply")
        .header("Authorization", "Bearer " + studentToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"electionCategoryId\":\"" + category.getId() + "\"}"))
      .andExpect(status().isConflict());

    // Own application is visible while PENDING
    mockMvc.perform(get("/api/contestants/my-application")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.id").value(applicationId.toString()))
      .andExpect(jsonPath("$.data.status").value("PENDING"));

    // Pending applicant cannot access contestant dashboard
    mockMvc.perform(get("/api/contestants/dashboard")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isForbidden());

    // Admin approves contestant application
    mockMvc.perform(patch("/api/admin/contestants/" + applicationId + "/approve")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.status").value("APPROVED"));

    // Student retains STUDENT role AND gained CONTESTANT role
    User refreshed = userRepository.findWithAuthoritiesById(student.getId()).orElseThrow();
    assertThat(refreshed.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(refreshed.hasRole(RoleName.CONTESTANT)).isTrue();
    assertThat(refreshed.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);

    // Existing student login still works and returns both roles
    mockMvc.perform(post("/api/auth/student-login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"matricNumber\":\"" + student.getMatricNumber() + "\",\"password\":\"StudentPass123\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.user.roles").isArray())
      .andExpect(content().string(containsString("STUDENT")))
      .andExpect(content().string(containsString("CONTESTANT")));

    // Assign approved contestant to an election with published results and an anonymous voter
    ContestantApplication approvedApp = applicationRepository.findById(applicationId).orElseThrow();
    LocalDateTime now = LocalDateTime.now();
    Election election = new Election(
      "Student Council 2026",
      "Annual election",
      now.minusDays(2),
      now.minusDays(1),
      admin,
      Set.of(category),
      now.minusDays(5)
    );
    election.close(admin, now.minusHours(4));
    election = electionRepository.save(election);

    ElectionPosition position = positionRepository.save(
      new ElectionPosition(election, "President", "president", "Leads student union", admin, now.minusDays(4))
    );
    candidateRepository.save(new ElectionPositionCandidate(position, approvedApp, admin, now.minusDays(3)));

    User voter = createStudent("STU/V" + randomSuffix(), AccountStatus.ACTIVE);
    ElectionBallot ballot = ballotRepository.save(new ElectionBallot(election, "BAL-" + randomSuffix(), now.minusDays(1)));
    selectionRepository.save(new BallotSelection(ballot, position, approvedApp));
    participationRepository.save(new ElectionParticipation(election, voter, now.minusDays(1), "VOTE-" + randomSuffix()));

    ElectionResult result = new ElectionResult(election);
    result.verify(admin, now.minusHours(3));
    result.publish(admin, now.minusHours(2));
    electionResultRepository.save(result);

    // Approved contestant can access dashboard with election, position, and published results
    // and response does NOT expose voter identity or ballot reference
    mockMvc.perform(get("/api/contestants/dashboard")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.profile.id").value(student.getId().toString()))
      .andExpect(jsonPath("$.data.application.status").value("APPROVED"))
      .andExpect(jsonPath("$.data.assignedElections[0].election.id").value(election.getId().toString()))
      .andExpect(jsonPath("$.data.assignedElections[0].positions[0].positionName").value("President"))
      .andExpect(jsonPath("$.data.assignedElections[0].resultsPublished").value(true))
      .andExpect(jsonPath("$.data.publishedResults[0].electionId").value(election.getId().toString()))
      .andExpect(jsonPath("$.data.publishedResults[0].positions[0].totalVotes").value(1))
      .andExpect(content().string(not(containsString(voter.getMatricNumber()))))
      .andExpect(content().string(not(containsString(voter.getEmail()))))
      .andExpect(content().string(not(containsString(ballot.getBallotReference()))));

    // Another contestant cannot see this contestant's application or dashboard
    User otherStudent = createStudent("STU/O" + randomSuffix(), AccountStatus.ACTIVE);
    String otherToken = jwtFor(otherStudent);
    mockMvc.perform(get("/api/contestants/my-application")
        .header("Authorization", "Bearer " + otherToken))
      .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/contestants/dashboard")
        .header("Authorization", "Bearer " + otherToken))
      .andExpect(status().isForbidden());

    // If approved contestant is suspended, access to contestant endpoints is revoked
    refreshed.setAccountStatus(AccountStatus.SUSPENDED);
    userRepository.save(refreshed);
    mockMvc.perform(get("/api/contestants/dashboard")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void rejectedApplicationPreservesActiveStudentStatusAndDeniesDashboard() throws Exception {
    User student = createStudent("STU/R" + randomSuffix(), AccountStatus.ACTIVE);
    String studentToken = jwtFor(student);
    String adminToken = jwtFor(admin);

    MvcResult applyResult = mockMvc.perform(post("/api/contestants/apply")
        .header("Authorization", "Bearer " + studentToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"electionCategoryId\":\"" + category.getId() + "\"}"))
      .andExpect(status().isCreated())
      .andReturn();
    UUID applicationId = UUID.fromString(
      jsonMapper.readTree(applyResult.getResponse().getContentAsString()).get("data").get("id").asString()
    );

    mockMvc.perform(patch("/api/admin/contestants/" + applicationId + "/reject")
        .header("Authorization", "Bearer " + adminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"reason\":\"Incomplete requirements\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.status").value("REJECTED"));

    User refreshed = userRepository.findWithAuthoritiesById(student.getId()).orElseThrow();
    assertThat(refreshed.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(refreshed.hasRole(RoleName.STUDENT)).isTrue();
    assertThat(refreshed.hasRole(RoleName.CONTESTANT)).isFalse();

    // Student can see rejected status on my-application
    mockMvc.perform(get("/api/contestants/my-application")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.status").value("REJECTED"))
      .andExpect(jsonPath("$.data.rejectionReason").value("Incomplete requirements"));

    // Rejected applicant cannot access contestant dashboard
    mockMvc.perform(get("/api/contestants/dashboard")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isForbidden());
  }

  @Test
  void pendingRejectedAndSuspendedStudentsCannotCallApplyEndpoint() throws Exception {
    for (AccountStatus status : new AccountStatus[]{AccountStatus.PENDING, AccountStatus.REJECTED, AccountStatus.SUSPENDED}) {
      User ineligible = createStudent("STU/I" + status.name().charAt(0) + randomSuffix(), status);
      String token = jwtFor(ineligible);

      mockMvc.perform(post("/api/contestants/apply")
          .header("Authorization", "Bearer " + token)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"electionCategoryId\":\"" + category.getId() + "\"}"))
        .andExpect(status().isUnauthorized());
    }
  }

  private User createStudent(String matricNumber, AccountStatus status) {
    Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
    User user = new User(
      "Student",
      "Applicant",
      matricNumber,
      matricNumber.toLowerCase().replace("/", "") + "@test.local",
      passwordService.encode("StudentPass123")
    );
    user.setAccountStatus(status);
    user.addRole(studentRole);
    return userRepository.save(user);
  }

  private String jwtFor(User user) {
    String username = user.getMatricNumber() != null
      ? user.getMatricNumber()
      : user.getEmail();
    return jwtService.generateAccessToken(userDetailsService.loadUserByUsername(username));
  }

  private String randomSuffix() {
    return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
  }
}
