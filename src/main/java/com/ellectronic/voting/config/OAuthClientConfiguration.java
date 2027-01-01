package com.ellectronic.voting.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistrations;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class OAuthClientConfiguration {

  @Bean
  @Conditional(OAuthClientConfiguredCondition.class)
  public ClientRegistrationRepository clientRegistrationRepository(
    Environment environment,
    Clock clock,
    AppleClientSecretGenerator appleClientSecretGenerator
  ) {
    List<ClientRegistration> registrations = new ArrayList<>();
    String googleClientId = property(environment, "app.oauth.google.client-id");
    String googleClientSecret = property(environment, "app.oauth.google.client-secret");
    if (googleClientId != null) {
      require(googleClientSecret, "GOOGLE_CLIENT_SECRET");
      String redirectUri = redirectUri(environment, "app.oauth.google.redirect-uri");
      registrations.add(ClientRegistrations.fromIssuerLocation("https://accounts.google.com")
        .registrationId("google")
        .clientId(googleClientId)
        .clientSecret(googleClientSecret)
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri(redirectUri)
        .scope("openid", "email", "profile")
        .userNameAttributeName("sub")
        .clientName("Google")
        .build());
    }

    String appleClientId = property(environment, "app.oauth.apple.client-id");
    if (appleClientId != null) {
      String teamId = required(environment, "app.oauth.apple.team-id", "APPLE_TEAM_ID");
      String keyId = required(environment, "app.oauth.apple.key-id", "APPLE_KEY_ID");
      String privateKey = required(environment, "app.oauth.apple.private-key", "APPLE_PRIVATE_KEY");
      String generatedClientSecret = appleClientSecretGenerator.generate(
        teamId,
        keyId,
        appleClientId,
        privateKey,
        clock
      );
      registrations.add(ClientRegistrations.fromIssuerLocation("https://appleid.apple.com")
        .registrationId("apple")
        .clientId(appleClientId)
        .clientSecret(generatedClientSecret)
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri(redirectUri(environment, "app.oauth.apple.redirect-uri"))
        .scope("openid", "email", "name")
        .userNameAttributeName("sub")
        .clientName("Apple")
        .build());
    }

    return new InMemoryClientRegistrationRepository(registrations);
  }

  private String redirectUri(Environment environment, String propertyName) {
    String configured = property(environment, propertyName);
    return configured == null ? "{baseUrl}/login/oauth2/code/{registrationId}" : configured;
  }

  private String required(Environment environment, String propertyName, String envName) {
    String value = property(environment, propertyName);
    require(value, envName);
    return value;
  }

  private String property(Environment environment, String propertyName) {
    String value = environment.getProperty(propertyName);
    return value == null || value.isBlank() ? null : value.trim();
  }

  private void require(String value, String envName) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(envName + " must be configured when OAuth is enabled.");
    }
  }
}
