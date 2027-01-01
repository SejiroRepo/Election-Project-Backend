package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.dto.StudentRegistrationResponse;
import com.ellectronic.voting.auth.oauth.dto.OAuthStudentCompletionRequest;
import com.ellectronic.voting.auth.oauth.service.OAuthRegistrationTicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth/oauth2")
public class OAuthRegistrationController {

  private final OAuthRegistrationTicketService registrationTicketService;

  public OAuthRegistrationController(OAuthRegistrationTicketService registrationTicketService) {
    this.registrationTicketService = registrationTicketService;
  }

  @PostMapping(value = "/complete-registration", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<StudentRegistrationResponse> completeRegistration(
    @Valid @RequestPart("request") OAuthStudentCompletionRequest request,
    @RequestPart("schoolIdImage") MultipartFile schoolIdImage,
    @RequestPart("registrationCode") String registrationCode
  ) {
    StudentRegistrationResponse response = registrationTicketService.complete(
      registrationCode,
      request.matricNumber(),
      schoolIdImage
    );
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }
}
