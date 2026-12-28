package com.ellectronic.voting.admin.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApiSecurityIT {

  @Autowired
  private MockMvc mockMvc;

  @Value("${app.frontend.url}")
  private String frontendUrl;

  @Test
  void configuredFrontendCanPreflightBearerRequests() throws Exception {
    mockMvc.perform(options("/api/auth/student-login")
        .header("Origin", frontendUrl)
        .header("Access-Control-Request-Method", "POST")
        .header("Access-Control-Request-Headers", "authorization,content-type"))
      .andExpect(status().isOk())
      .andExpect(header().string("Access-Control-Allow-Origin", frontendUrl))
      .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
      .andExpect(header().string("Access-Control-Allow-Headers", containsStringIgnoringCase("authorization")));
  }

  @Test
  void unauthorizedFrontendOriginIsRejected() throws Exception {
    mockMvc.perform(options("/api/auth/student-login")
        .header("Origin", "https://untrusted.invalid")
        .header("Access-Control-Request-Method", "POST"))
      .andExpect(status().isForbidden())
      .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
  }

  @Test
  void publicAuthenticationEndpointRemainsAccessibleFromConfiguredFrontend() throws Exception {
    mockMvc.perform(post("/api/auth/student-login")
        .header("Origin", frontendUrl)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{}"))
      .andExpect(status().isBadRequest())
      .andExpect(header().string("Access-Control-Allow-Origin", frontendUrl));
  }

  @Test
  void protectedEndpointsRemainAuthenticatedAndExposeCorsResponse() throws Exception {
    mockMvc.perform(get("/api/admin/users").header("Origin", frontendUrl))
      .andExpect(status().isUnauthorized())
      .andExpect(header().string("Access-Control-Allow-Origin", frontendUrl));
  }

  @Test
  void unauthenticatedAccessIsDenied() throws Exception {
    mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/election-categories")).andExpect(status().isUnauthorized());
    mockMvc.perform(post("/api/admin/election-categories")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"GOVERNORSHIP\"}"))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void studentCannotPerformAdminOperations() throws Exception {
    mockMvc.perform(get("/api/admin/users")
        .with(user("student").authorities(authority("ROLE_STUDENT"), authority("STUDENT_VIEW"))))
      .andExpect(status().isForbidden());
    mockMvc.perform(patch("/api/admin/users/11111111-1111-1111-1111-111111111111/approve")
        .with(user("student").authorities(authority("ROLE_STUDENT"), authority("STUDENT_APPROVE"))))
      .andExpect(status().isForbidden());
  }

  @Test
  void contestantCannotPerformAdminOperations() throws Exception {
    mockMvc.perform(get("/api/admin/users")
        .with(user("contestant").authorities(authority("ROLE_CONTESTANT"), authority("CONTESTANT_VIEW"))))
      .andExpect(status().isForbidden());
  }

  @Test
  void adminWithoutRequiredPermissionIsDenied() throws Exception {
    mockMvc.perform(get("/api/admin/users")
        .with(user("admin").authorities(authority("ROLE_ADMIN"))))
      .andExpect(status().isForbidden());
    mockMvc.perform(post("/api/admin/election-categories")
        .with(user("admin").authorities(authority("ROLE_ADMIN"), authority("STUDENT_VIEW")))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"GOVERNORSHIP\"}"))
      .andExpect(status().isForbidden());
  }

  @Test
  void adminWithPermissionCanListStudents() throws Exception {
    mockMvc.perform(get("/api/admin/users")
        .with(user("admin").authorities(authority("ROLE_ADMIN"), authority("STUDENT_VIEW"))))
      .andExpect(status().isOk());
  }

  @Test
  void superAdminCanListStudents() throws Exception {
    mockMvc.perform(get("/api/admin/users")
        .with(user("super").authorities(authority("ROLE_SUPER_ADMIN"), authority("STUDENT_VIEW"))))
      .andExpect(status().isOk());
  }

  @Test
  void studentWithCategoryViewCanListCategories() throws Exception {
    mockMvc.perform(get("/api/election-categories")
        .with(user("student").authorities(authority("ROLE_STUDENT"), authority("ELECTION_CATEGORY_VIEW"))))
      .andExpect(status().isOk());
  }

  private static SimpleGrantedAuthority authority(String value) {
    return new SimpleGrantedAuthority(value);
  }
}
