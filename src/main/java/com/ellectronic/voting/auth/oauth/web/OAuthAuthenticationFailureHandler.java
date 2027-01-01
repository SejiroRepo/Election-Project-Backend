package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.config.FrontendProperties;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Component
public class OAuthAuthenticationFailureHandler implements AuthenticationFailureHandler {

  private final FrontendProperties frontendProperties;
  private final String callbackPath;

  public OAuthAuthenticationFailureHandler(
    FrontendProperties frontendProperties,
    org.springframework.core.env.Environment environment
  ) {
    this.frontendProperties = frontendProperties;
    String configuredCallbackPath = environment.getProperty("app.oauth.frontend-callback-path");
    this.callbackPath = configuredCallbackPath == null || configuredCallbackPath.isBlank()
      ? "/auth/oauth/callback"
      : configuredCallbackPath.trim();
  }

  @Override
  public void onAuthenticationFailure(
    HttpServletRequest request,
    HttpServletResponse response,
    AuthenticationException exception
  ) throws IOException, ServletException {
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("Pragma", "no-cache");
    response.setHeader("Referrer-Policy", "no-referrer");
    String callbackUrl = UriComponentsBuilder.fromUriString(frontendProperties.url())
      .path(callbackPath)
      .queryParam("error", "provider_authentication_failed")
      .build()
      .encode()
      .toUriString();
    response.sendRedirect(callbackUrl);
  }
}
