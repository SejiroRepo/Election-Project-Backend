package com.ellectronic.voting.election.controller;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.common.exception.GlobalExceptionHandler;
import com.ellectronic.voting.election.dto.CreateElectionCategoryRequest;
import com.ellectronic.voting.election.dto.ElectionCategoryResponse;
import com.ellectronic.voting.election.service.ElectionCategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminElectionCategoryControllerTest {

  @Mock
  private ElectionCategoryService electionCategoryService;

  private MockMvc mockMvc;
  private JsonMapper jsonMapper;

  @BeforeEach
  void setUp() {
    jsonMapper = JsonMapper.builder().build();
    mockMvc = MockMvcBuilders.standaloneSetup(new AdminElectionCategoryController(electionCategoryService))
      .setControllerAdvice(new GlobalExceptionHandler())
      .setMessageConverters(new JacksonJsonHttpMessageConverter(jsonMapper))
      .build();
  }

  @Test
  void createReturnsCreatedCategory() throws Exception {
    UUID categoryId = UUID.randomUUID();
    UUID adminId = UUID.randomUUID();
    when(electionCategoryService.create(any(CreateElectionCategoryRequest.class)))
      .thenReturn(new ElectionCategoryResponse(
        categoryId,
        "GOVERNORSHIP",
        LocalDateTime.of(2026, 1, 1, 10, 0),
        LocalDateTime.of(2026, 1, 1, 10, 0),
        new UserSummaryResponse(adminId, "Ada", "Admin", "Ada Admin")
      ));

    mockMvc.perform(post("/api/admin/election-categories")
        .contentType(MediaType.APPLICATION_JSON)
        .content(jsonMapper.writeValueAsString(new CreateElectionCategoryRequest("GOVERNORSHIP"))))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.data.name").value("GOVERNORSHIP"))
      .andExpect(jsonPath("$.data.createdBy.displayName").value("Ada Admin"));
  }

  @Test
  void createRejectsBlankName() throws Exception {
    mockMvc.perform(post("/api/admin/election-categories")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
          {"name":"  "}
          """))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.success").value(false));
  }
}
