package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.service.OAuthAuthenticationOutcome;
import com.ellectronic.voting.auth.oauth.service.OAuthAuthenticationService;
import com.ellectronic.voting.auth.oauth.service.OAuthLinkStateService;
import com.ellectronic.voting.config.FrontendProperties;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component
public class OAuthAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

  private final OAuthAuthenticationService authenticationService;
  private final OAuthLinkStateService linkStateService;
  private final FrontendProperties frontendProperties;
  private final String callbackPath;
  private final ObjectMapper objectMapper = new ObjectMapper();

  public OAuthAuthenticationSuccessHandler(
    OAuthAuthenticationService authenticationService,
    OAuthLinkStateService linkStateService,
    FrontendProperties frontendProperties,
    org.springframework.core.env.Environment environment
  ) {
    this.authenticationService = authenticationService;
    this.linkStateService = linkStateService;
    this.frontendProperties = frontendProperties;
    String configuredCallbackPath = environment.getProperty("app.oauth.frontend-callback-path");
    this.callbackPath = configuredCallbackPath == null || configuredCallbackPath.isBlank()
      ? "/auth/oauth/callback"
      : configuredCallbackPath.trim();
    if (!callbackPath.matches("^/[A-Za-z0-9/_-]*$")) {
      throw new IllegalArgumentException("OAUTH_FRONTEND_CALLBACK_PATH must be an absolute frontend path.");
    }
  }

  @Override
  public void onAuthenticationSuccess(
    HttpServletRequest request,
    HttpServletResponse response,
    org.springframework.security.core.Authentication authentication
  ) throws IOException, ServletException {
    setSensitiveRedirectHeaders(response);
    if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)
      || !(oauthAuthentication.getPrincipal() instanceof OidcUser oidcUser)) {
      response.sendRedirect(callbackUrl("error", "provider_authentication_failed"));
      return;
    }

    OAuthProvider provider;
    try {
      provider = OAuthProvider.fromRegistrationId(oauthAuthentication.getAuthorizedClientRegistrationId());
    } catch (IllegalArgumentException exception) {
      response.sendRedirect(callbackUrl("error", "provider_authentication_failed"));
      return;
    }

    String subject = oidcUser.getSubject();
    String email = stringClaim(oidcUser, "email");
    boolean emailVerified = isVerified(oidcUser.getClaims().get("email_verified"));
    String firstName = stringClaim(oidcUser, "given_name");
    String lastName = stringClaim(oidcUser, "family_name");
    if (provider == OAuthProvider.APPLE) {
      AppleName appleName = readAppleName(request.getParameter("user"));
      firstName = firstNonBlank(firstName, appleName.firstName());
      lastName = firstNonBlank(lastName, appleName.lastName());
    }

    Optional<UUID> linkUserId = linkStateService.consume(
      request,
      request.getParameter("state"),
      provider
    );
    try {
      if (linkUserId.isPresent()) {
        authenticationService.link(linkUserId.get(), provider, subject, email, emailVerified);
        response.sendRedirect(callbackUrl("linked", provider.name().toLowerCase(java.util.Locale.ROOT)));
        return;
      }

      OAuthAuthenticationOutcome outcome = authenticationService.authenticate(
        provider,
        subject,
        email,
        emailVerified,
        firstName,
        lastName
      );
      if (outcome.registrationPending()) {
        if (outcome.registrationCode() != null) {
          response.sendRedirect(callbackUrl("registration_code", outcome.registrationCode()));
        } else {
          response.sendRedirect(callbackUrl("status", "registration-pending"));
        }
      } else {
        response.sendRedirect(callbackUrl("code", outcome.handoffCode()));
      }
    } catch (org.springframework.security.core.AuthenticationException exception) {
      response.sendRedirect(callbackUrl("error", "account_unavailable"));
    } catch (com.ellectronic.voting.common.exception.DuplicateResourceException
      | com.ellectronic.voting.common.exception.ConflictException
      | com.ellectronic.voting.common.exception.BusinessRuleException exception) {
      response.sendRedirect(callbackUrl("error", "account_action_required"));
    }
  }

  private void setSensitiveRedirectHeaders(HttpServletResponse response) {
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("Pragma", "no-cache");
    response.setHeader("Referrer-Policy", "no-referrer");
  }

  private boolean isVerified(Object value) {
    return Boolean.TRUE.equals(value) || "true".equalsIgnoreCase(String.valueOf(value));
  }

  private String stringClaim(OidcUser user, String claimName) {
    Object claim = user.getClaims().get(claimName);
    return claim instanceof String stringValue ? stringValue : null;
  }

  private AppleName readAppleName(String profile) {
    if (profile == null || profile.isBlank()) {
      return new AppleName(null, null);
    }

    try {
      JsonNode name = objectMapper.readTree(profile).path("name");
      return new AppleName(
        name.path("firstName").asText(null),
        name.path("lastName").asText(null)
      );
    } catch (JacksonException exception) {
      return new AppleName(null, null);
    }
  }

  private String firstNonBlank(String preferred, String alternate) {
    return preferred == null || preferred.isBlank() ? alternate : preferred;
  }

  private String callbackUrl(String parameter, String value) {
    return UriComponentsBuilder.fromUriString(frontendProperties.url())
      .path(callbackPath)
      .queryParam(parameter, value)
      .build()
      .encode()
      .toUriString();
  }

  private record AppleName(String firstName, String lastName) {
  }
}
