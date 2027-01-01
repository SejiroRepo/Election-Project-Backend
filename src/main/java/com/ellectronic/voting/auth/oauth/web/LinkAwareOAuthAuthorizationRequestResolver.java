package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.service.OAuthLinkStateService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

public class LinkAwareOAuthAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {

  private final DefaultOAuth2AuthorizationRequestResolver delegate;
  private final OAuthLinkStateService linkStateService;

  public LinkAwareOAuthAuthorizationRequestResolver(
    ClientRegistrationRepository clientRegistrationRepository,
    OAuthLinkStateService linkStateService
  ) {
    delegate = new DefaultOAuth2AuthorizationRequestResolver(
      clientRegistrationRepository,
      "/oauth2/authorization"
    );
    delegate.setAuthorizationRequestCustomizer(builder -> {
      org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers
        .withPkce().accept(builder);
    });
    this.linkStateService = linkStateService;
  }

  @Override
  public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
    return configure(request, delegate.resolve(request));
  }

  @Override
  public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
    return configure(request, delegate.resolve(request, clientRegistrationId));
  }

  private OAuth2AuthorizationRequest configure(
    HttpServletRequest request,
    OAuth2AuthorizationRequest authorizationRequest
  ) {
    if (authorizationRequest == null) {
      return null;
    }

    String registrationId = request.getRequestURI()
      .substring(request.getRequestURI().lastIndexOf('/') + 1);
    if ("apple".equals(registrationId)) {
      authorizationRequest = OAuth2AuthorizationRequest.from(authorizationRequest)
        .additionalParameters(parameters -> parameters.put("response_mode", "form_post"))
        .build();
    }
    try {
      linkStateService.bindAuthorizationState(
        request,
        OAuthProvider.fromRegistrationId(registrationId),
        authorizationRequest.getState()
      );
    } catch (IllegalArgumentException ignored) {
      // Unknown registrations are rejected by the delegate.
    }
    return authorizationRequest;
  }
}
