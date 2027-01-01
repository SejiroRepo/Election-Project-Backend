package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.dto.OAuthLinkStartResponse;
import com.ellectronic.voting.auth.oauth.service.OAuthAuthenticationService;
import com.ellectronic.voting.auth.oauth.service.OAuthLinkStateService;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.security.user.AppUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth/oauth2/providers")
public class OAuthAccountController {

  private final OAuthAuthenticationService authenticationService;
  private final OAuthLinkStateService linkStateService;
  private final ObjectProvider<ClientRegistrationRepository> clientRegistrations;

  public OAuthAccountController(
    OAuthAuthenticationService authenticationService,
    OAuthLinkStateService linkStateService,
    ObjectProvider<ClientRegistrationRepository> clientRegistrations
  ) {
    this.authenticationService = authenticationService;
    this.linkStateService = linkStateService;
    this.clientRegistrations = clientRegistrations;
  }

  @GetMapping
  public ResponseEntity<ApiResponse<List<String>>> providers(Authentication authentication) {
    return ResponseEntity.ok(ApiResponse.success(
      "Linked providers retrieved successfully",
      authenticationService.linkedProviders(currentUser(authentication).getId())
    ));
  }

  @PostMapping("/{provider}/link")
  public ResponseEntity<ApiResponse<OAuthLinkStartResponse>> beginLink(
    @PathVariable String provider,
    Authentication authentication,
    HttpServletRequest request
  ) {
    OAuthProvider selectedProvider = parseProvider(provider);
    ClientRegistrationRepository repository = clientRegistrations.getIfAvailable();
    if (repository == null || repository.findByRegistrationId(provider.toLowerCase(Locale.ROOT)) == null) {
      throw new ResourceNotFoundException("The selected OAuth provider is not configured.");
    }

    linkStateService.begin(request, selectedProvider, currentUser(authentication).getId());
    OAuthLinkStartResponse body = new OAuthLinkStartResponse(
      "/oauth2/authorization/" + provider.toLowerCase(Locale.ROOT)
    );
    return ResponseEntity.ok(ApiResponse.success("Provider linking started", body));
  }

  @DeleteMapping("/{provider}")
  public ResponseEntity<ApiResponse<Void>> unlink(
    @PathVariable String provider,
    Authentication authentication
  ) {
    authenticationService.unlink(currentUser(authentication).getId(), parseProvider(provider));
    return ResponseEntity.ok(ApiResponse.success("Provider unlinked successfully"));
  }

  private OAuthProvider parseProvider(String provider) {
    try {
      return OAuthProvider.fromRegistrationId(provider);
    } catch (IllegalArgumentException exception) {
      throw new ResourceNotFoundException("The selected OAuth provider is not supported.");
    }
  }

  private AppUserDetails currentUser(Authentication authentication) {
    if (authentication == null || !(authentication.getPrincipal() instanceof AppUserDetails details)) {
      throw new org.springframework.security.authentication.InsufficientAuthenticationException(
        "Authentication is required."
      );
    }
    return details;
  }
}
