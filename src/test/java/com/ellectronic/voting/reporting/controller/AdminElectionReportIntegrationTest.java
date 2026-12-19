package com.ellectronic.voting.reporting.controller;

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
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminElectionReportIntegrationTest {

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

  private User admin;
  private User studentVoter;
  private Election election;
  private ElectionBallot ballot;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
    admin = new User("Report", "Admin", null, "report-admin-" + suffix.toLowerCase() + "@test.local", passwordService.encode("AdminPass123"));
    admin.setAccountStatus(AccountStatus.ACTIVE);
    admin.setPasswordChangeRequired(false);
    admin.addRole(adminRole);
    admin = userRepository.save(admin);

    ElectionCategory category = categoryRepository.save(new ElectionCategory("REP_" + suffix, admin));
    LocalDateTime now = LocalDateTime.now();

    election = new Election(
      "Senate Election " + suffix,
      "Annual Senate Election",
      now.minusDays(2),
      now.minusDays(1),
      admin,
      Set.of(category),
      now.minusDays(5)
    );
    election.publish(admin, now.minusDays(4));
    election.close(admin, now.minusHours(3));
    election = electionRepository.save(election);

    ElectionPosition presidentPos = positionRepository.save(
      new ElectionPosition(election, "President", "president", "Chief officer", admin, now.minusDays(4))
    );

    User contestantUser = createStudent("STU/RC" + suffix);
    contestantUser.addRole(roleRepository.findByName(RoleName.CONTESTANT).orElseThrow());
    contestantUser = userRepository.save(contestantUser);

    ContestantApplication app = new ContestantApplication(contestantUser, category, now.minusDays(4));
    app.approve(admin);
    app = applicationRepository.save(app);

    candidateRepository.save(new ElectionPositionCandidate(presidentPos, app, admin, now.minusDays(3)));

    studentVoter = createStudent("STU/RV" + suffix);
    ballot = ballotRepository.save(new ElectionBallot(election, "BAL-SECRET-" + suffix, now.minusDays(1)));
    selectionRepository.save(new BallotSelection(ballot, presidentPos, app));
    participationRepository.save(new ElectionParticipation(election, studentVoter, now.minusDays(1), "VOTE-CONF-" + suffix));
  }

  @Test
  void authorizedAdminRetrievesSummaryResultsAndParticipationReportsWithoutVoterLeak() throws Exception {
    String adminToken = jwtFor(admin);
    String studentToken = jwtFor(studentVoter);

    // Unpublished results remain blocked on public/student results endpoint
    mockMvc.perform(get("/api/elections/" + election.getId() + "/results")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isBadRequest());

    // Admin summary report
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/summary")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.electionId").value(election.getId().toString()))
      .andExpect(jsonPath("$.data.totalPositions").value(1))
      .andExpect(jsonPath("$.data.totalCandidates").value(1))
      .andExpect(jsonPath("$.data.totalParticipants").value(1))
      .andExpect(jsonPath("$.data.resultStatus").value("UNVERIFIED"))
      .andExpect(jsonPath("$.data.resultsPublished").value(false))
      .andExpect(content().string(not(containsString(studentVoter.getMatricNumber()))))
      .andExpect(content().string(not(containsString(ballot.getBallotReference()))));

    // Admin results report
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/results")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.resultStatus").value("UNVERIFIED"))
      .andExpect(jsonPath("$.data.verified").value(false))
      .andExpect(jsonPath("$.data.published").value(false))
      .andExpect(jsonPath("$.data.positions[0].positionName").value("President"))
      .andExpect(jsonPath("$.data.positions[0].totalVotes").value(1))
      .andExpect(content().string(not(containsString(studentVoter.getMatricNumber()))))
      .andExpect(content().string(not(containsString(ballot.getBallotReference()))));

    // Admin participation report
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/participation")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.electionId").value(election.getId().toString()))
      .andExpect(jsonPath("$.data.totalParticipants").value(1))
      .andExpect(content().string(not(containsString(studentVoter.getMatricNumber()))))
      .andExpect(content().string(not(containsString(ballot.getBallotReference()))));
  }

  @Test
  void exportsCsvAndXlsxWithProperHeadersAndNoBallotOrVoterExposure() throws Exception {
    ElectionResult result = new ElectionResult(election);
    result.verify(admin, LocalDateTime.now().minusHours(2));
    result.publish(admin, LocalDateTime.now().minusHours(1));
    electionResultRepository.save(result);

    String adminToken = jwtFor(admin);

    // CSV export
    MvcResult csvResult = mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/export")
        .param("type", "RESULTS")
        .param("format", "CSV")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
      .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
      .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("-results-report.csv")))
      .andReturn();

    String csv = new String(csvResult.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    assertThat(csv).contains("Election Title,Result Status,Position,Candidate Name,Votes,Percentage,Rank,Winner,Is Tie");
    assertThat(csv).contains("PUBLISHED");
    assertThat(csv).contains("President");
    assertThat(csv).doesNotContain(studentVoter.getMatricNumber());
    assertThat(csv).doesNotContain(studentVoter.getEmail());
    assertThat(csv).doesNotContain(ballot.getBallotReference());

    // XLSX export
    MvcResult xlsxResult = mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/export")
        .param("type", "SUMMARY")
        .param("format", "XLSX")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isOk())
      .andExpect(header().string(
        HttpHeaders.CONTENT_TYPE,
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
      ))
      .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("-summary-report.xlsx")))
      .andReturn();

    try (ReadableWorkbook workbook = new ReadableWorkbook(
      new ByteArrayInputStream(xlsxResult.getResponse().getContentAsByteArray())
    )) {
      Sheet sheet = workbook.getFirstSheet();
      assertThat(sheet.getName()).isEqualTo("Election Summary");
      List<Row> rows = sheet.read();
      assertThat(rows.get(0).getCellText(0)).isEqualTo("Metric");
      assertThat(rows.get(0).getCellText(1)).isEqualTo("Value");
      String allCells = rows.stream()
        .flatMap(row -> row.stream().map(cell -> cell == null ? "" : cell.getText()))
        .reduce("", (a, b) -> a + " " + b);
      assertThat(allCells).contains("PUBLISHED");
      assertThat(allCells).doesNotContain(studentVoter.getMatricNumber());
      assertThat(allCells).doesNotContain(ballot.getBallotReference());
    }
  }

  @Test
  void enforcesAuthorizationAndParameterValidationOnReportEndpoints() throws Exception {
    String studentToken = jwtFor(studentVoter);
    String adminToken = jwtFor(admin);

    // Unauthenticated denied
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/summary"))
      .andExpect(status().isUnauthorized());

    // Student forbidden from reports and exports
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/summary")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isForbidden());
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/export")
        .param("type", "SUMMARY")
        .param("format", "CSV")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isForbidden());

    // Unknown election returns 404
    mockMvc.perform(get("/api/admin/elections/" + UUID.randomUUID() + "/reports/summary")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isNotFound());

    // Invalid export format/type or missing parameter returns 400
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/export")
        .param("type", "INVALID")
        .param("format", "CSV")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isBadRequest());
    mockMvc.perform(get("/api/admin/elections/" + election.getId() + "/reports/export")
        .param("type", "SUMMARY")
        .header("Authorization", "Bearer " + adminToken))
      .andExpect(status().isBadRequest());
  }

  private User createStudent(String matricNumber) {
    User user = new User(
      "Student",
      "Voter",
      matricNumber,
      matricNumber.toLowerCase().replace("/", "") + "@test.local",
      passwordService.encode("StudentPass123")
    );
    user.setAccountStatus(AccountStatus.ACTIVE);
    user.addRole(roleRepository.findByName(RoleName.STUDENT).orElseThrow());
    return userRepository.save(user);
  }

  private String jwtFor(User user) {
    String username = user.getMatricNumber() != null ? user.getMatricNumber() : user.getEmail();
    return jwtService.generateAccessToken(userDetailsService.loadUserByUsername(username));
  }
}
