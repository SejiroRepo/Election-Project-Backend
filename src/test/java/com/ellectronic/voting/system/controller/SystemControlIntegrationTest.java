package com.ellectronic.voting.system.controller;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.auth.repository.UserRepository;
import com.ellectronic.voting.common.enums.AccountStatus;
import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.election.entity.ElectionCategory;
import com.ellectronic.voting.election.repository.ElectionCategoryRepository;
import com.ellectronic.voting.notification.email.sender.EmailSender;
import com.ellectronic.voting.security.jwt.JwtService;
import com.ellectronic.voting.security.repository.RoleRepository;
import com.ellectronic.voting.security.service.CustomUserDetailsService;
import com.ellectronic.voting.security.service.PasswordService;
import com.ellectronic.voting.system.entity.SystemSetting;
import com.ellectronic.voting.system.enums.SystemSettingKey;
import com.ellectronic.voting.system.repository.SystemSettingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SystemControlIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private RoleRepository roleRepository;
  @Autowired private SystemSettingRepository settingRepository;
  @Autowired private ElectionCategoryRepository categoryRepository;
  @Autowired private PasswordService passwordService;
  @Autowired private JwtService jwtService;
  @Autowired private CustomUserDetailsService userDetailsService;

  @MockitoBean
  private EmailSender emailSender;

  private User superAdmin;
  private User regularAdmin;
  private User student;
  private ElectionCategory category;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    superAdmin = new User("Super", "Config", null, "super-cfg-" + suffix + "@test.local", passwordService.encode("SuperPass123"));
    superAdmin.setAccountStatus(AccountStatus.ACTIVE);
    superAdmin.setPasswordChangeRequired(false);
    superAdmin.addRole(roleRepository.findByName(RoleName.SUPER_ADMIN).orElseThrow());
    superAdmin = userRepository.save(superAdmin);

    regularAdmin = new User("Plain", "Admin", null, "plain-cfg-" + suffix + "@test.local", passwordService.encode("AdminPass123"));
    regularAdmin.setAccountStatus(AccountStatus.ACTIVE);
    regularAdmin.setPasswordChangeRequired(false);
    regularAdmin.addRole(roleRepository.findByName(RoleName.ADMIN).orElseThrow());
    regularAdmin = userRepository.save(regularAdmin);

    student = new User("Student", "Config", "STU/CFG" + suffix.toUpperCase(), "student-cfg-" + suffix + "@test.local", passwordService.encode("StudentPass123"));
    student.setAccountStatus(AccountStatus.ACTIVE);
    student.addRole(roleRepository.findByName(RoleName.STUDENT).orElseThrow());
    student = userRepository.save(student);

    category = categoryRepository.save(new ElectionCategory("CFG_" + suffix.toUpperCase(), superAdmin));
  }

  @AfterEach
  void resetSettingsToDefaults() {
    LocalDateTime now = LocalDateTime.now();
    for (SystemSettingKey key : SystemSettingKey.values()) {
      settingRepository.findBySettingKey(key.name()).ifPresent(setting -> {
        setting.updateValue(key.defaultValue(), null, now);
        settingRepository.saveAndFlush(setting);
      });
    }
  }

  @Test
  void managesPermittedSettingsEnforcesAuthorizationAndBlocksSecrets() throws Exception {
    String superAdminToken = jwtFor(superAdmin);
    String plainAdminToken = jwtFor(regularAdmin);
    String studentToken = jwtFor(student);

    // Unauthorized users blocked
    mockMvc.perform(get("/api/admin/system-settings")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/admin/system-settings")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isForbidden());
    mockMvc.perform(get("/api/admin/system-settings")
        .header("Authorization", "Bearer " + plainAdminToken))
      .andExpect(status().isForbidden());

    // Authorized super admin retrieves all settings
    mockMvc.perform(get("/api/admin/system-settings")
        .header("Authorization", "Bearer " + superAdminToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.length()").value(SystemSettingKey.values().length));

    // Secret keys cannot be read or modified
    mockMvc.perform(get("/api/admin/system-settings/JWT_SECRET")
        .header("Authorization", "Bearer " + superAdminToken))
      .andExpect(status().isNotFound());
    mockMvc.perform(put("/api/admin/system-settings/DB_PASSWORD")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"compromised\"}"))
      .andExpect(status().isBadRequest());

    // Invalid value rejected
    mockMvc.perform(put("/api/admin/system-settings/MAINTENANCE_MODE")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"not-a-boolean\"}"))
      .andExpect(status().isBadRequest());

    // Duplicate setting key prevented at database level
    assertThatThrownBy(() -> settingRepository.saveAndFlush(new SystemSetting(
      SystemSettingKey.MAINTENANCE_MODE.name(),
      "false",
      "duplicate",
      superAdmin,
      LocalDateTime.now()
    ))).isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void maintenanceModeBlocksStudentsAllowsHealthChecksAndAdminsAndTakesEffectImmediately() throws Exception {
    String superAdminToken = jwtFor(superAdmin);
    String studentToken = jwtFor(student);

    // Enable maintenance mode with custom message
    mockMvc.perform(put("/api/admin/system-settings/MAINTENANCE_MESSAGE")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"Scheduled maintenance in progress.\"}"))
      .andExpect(status().isOk());

    mockMvc.perform(put("/api/admin/system-settings/MAINTENANCE_MODE")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"true\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.value").value("true"))
      .andExpect(jsonPath("$.data.updatedBy.id").value(superAdmin.getId().toString()));

    // Student request blocked with 503 and configured maintenance message
    mockMvc.perform(get("/api/election-categories")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isServiceUnavailable())
      .andExpect(jsonPath("$.success").value(false))
      .andExpect(jsonPath("$.message").value("Scheduled maintenance in progress."));

    // Health check remains accessible during maintenance mode
    mockMvc.perform(get("/actuator/health"))
      .andExpect(status().isOk());

    // Admin login remains accessible so administrators can log in and disable maintenance mode
    mockMvc.perform(post("/api/auth/admin-login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"" + superAdmin.getEmail() + "\",\"password\":\"SuperPass123\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

    // Admin disables maintenance mode — takes effect immediately without restart
    mockMvc.perform(put("/api/admin/system-settings/MAINTENANCE_MODE")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"false\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.value").value("false"));

    // Student request succeeds immediately after disabling maintenance mode
    mockMvc.perform(get("/api/election-categories")
        .header("Authorization", "Bearer " + studentToken))
      .andExpect(status().isOk());
  }

  @Test
  void registrationAndContestantApplicationControlsEnforcedServerSideWhileExistingLoginWorks() throws Exception {
    String superAdminToken = jwtFor(superAdmin);
    String studentToken = jwtFor(student);

    // Disable student registrations and contestant applications
    mockMvc.perform(put("/api/admin/system-settings/STUDENT_REGISTRATION_ENABLED")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"false\"}"))
      .andExpect(status().isOk());

    mockMvc.perform(put("/api/admin/system-settings/CONTESTANT_APPLICATIONS_ENABLED")
        .header("Authorization", "Bearer " + superAdminToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"value\":\"false\"}"))
      .andExpect(status().isOk());

    // New student registration is blocked with 400
    MockMultipartFile requestPart = new MockMultipartFile(
      "request",
      "",
      MediaType.APPLICATION_JSON_VALUE,
      "{\"firstName\":\"New\",\"lastName\":\"Student\",\"matricNumber\":\"STU/NEW999\",\"email\":\"new999@test.local\",\"password\":\"Password123!\"}"
        .getBytes(StandardCharsets.UTF_8)
    );
    MockMultipartFile imagePart = new MockMultipartFile(
      "schoolIdImage",
      "id.png",
      "image/png",
      new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}
    );
    mockMvc.perform(multipart("/api/auth/student-register")
        .file(requestPart)
        .file(imagePart))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.message").value("Student registration is currently disabled by the administrator."));

    // New contestant application is blocked with 400
    mockMvc.perform(post("/api/contestants/apply")
        .header("Authorization", "Bearer " + studentToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"electionCategoryId\":\"" + category.getId() + "\"}"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.message").value("Contestant applications are currently disabled by the administrator."));

    // Existing registered student can still authenticate normally
    mockMvc.perform(post("/api/auth/student-login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"matricNumber\":\"" + student.getMatricNumber() + "\",\"password\":\"StudentPass123\"}"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
  }

  private String jwtFor(User user) {
    String username = user.getMatricNumber() != null ? user.getMatricNumber() : user.getEmail();
    return jwtService.generateAccessToken(userDetailsService.loadUserByUsername(username));
  }
}
