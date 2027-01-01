package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.service.OAuthLinkStateService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthAuthorizationRequestTest {

  @Test
  void appleAuthorizationUsesNonceStatePkceAndFormPostResponseMode() {
    OAuth2AuthorizationRequest authorizationRequest = resolveFor("apple");

    assertThat(authorizationRequest.getState()).isNotBlank();
    assertThat(authorizationRequest.getAdditionalParameters())
      .containsKeys("nonce", "code_challenge", "code_challenge_method", "response_mode")
      .containsEntry("response_mode", "form_post")
      .containsEntry("code_challenge_method", "S256");
    assertThat(authorizationRequest.getAttributes()).containsKey("nonce");
    assertThat(authorizationRequest.getAttributes()).containsKey("code_verifier");
  }

  @Test
  void googleAuthorizationRequestsOnlyOidcProfileScopesAndUsesPkce() {
    OAuth2AuthorizationRequest authorizationRequest = resolveFor("google");

    assertThat(authorizationRequest.getScopes()).containsExactlyInAnyOrder("openid", "email", "profile");
    assertThat(authorizationRequest.getAdditionalParameters())
      .containsKeys("nonce", "code_challenge", "code_challenge_method")
      .doesNotContainKey("response_mode");
    assertThat(authorizationRequest.getState()).isNotBlank();
  }

  private OAuth2AuthorizationRequest resolveFor(String registrationId) {
    ClientAuthenticationMethod authenticationMethod = registrationId.equals("apple")
      ? ClientAuthenticationMethod.CLIENT_SECRET_POST
      : ClientAuthenticationMethod.CLIENT_SECRET_BASIC;
    ClientRegistration registration = ClientRegistration.withRegistrationId(registrationId)
      .clientId("client-id")
      .clientSecret("client-secret")
      .clientAuthenticationMethod(authenticationMethod)
      .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
      .redirectUri("https://backend.example/login/oauth2/code/" + registrationId)
      .scope(registrationId.equals("apple")
        ? new String[] {"openid", "email", "name"}
        : new String[] {"openid", "email", "profile"})
      .authorizationUri("https://provider.example/authorize")
      .tokenUri("https://provider.example/token")
      .jwkSetUri("https://provider.example/keys")
      .userNameAttributeName("sub")
      .clientName(registrationId)
      .build();
    LinkAwareOAuthAuthorizationRequestResolver resolver =
      new LinkAwareOAuthAuthorizationRequestResolver(
        new InMemoryClientRegistrationRepository(registration),
        new OAuthLinkStateService(Clock.systemUTC())
      );
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/oauth2/authorization/" + registrationId);
    request.setServletPath("/oauth2/authorization/" + registrationId);
    return resolver.resolve(request);
  }
}
