package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthLinkStateServiceTest {

  private final Clock clock = Clock.fixed(
    Instant.parse("2026-12-29T12:00:00Z"),
    ZoneOffset.UTC
  );
  private OAuthLinkStateService service;

  @BeforeEach
  void setUp() {
    service = new OAuthLinkStateService(clock);
  }

  @Test
  void authorizationStateIsBoundToAuthenticatedUserAndConsumedOnce() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    UUID userId = UUID.randomUUID();
    service.begin(request, OAuthProvider.GOOGLE, userId);
    service.bindAuthorizationState(request, OAuthProvider.GOOGLE, "provider-state");

    assertThat(service.consume(request, "provider-state", OAuthProvider.GOOGLE)).contains(userId);
    assertThat(service.consume(request, "provider-state", OAuthProvider.GOOGLE)).isEmpty();
  }

  @Test
  void mismatchedProviderDoesNotBindLinkTarget() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    service.begin(request, OAuthProvider.GOOGLE, UUID.randomUUID());
    service.bindAuthorizationState(request, OAuthProvider.APPLE, "apple-state");

    assertThat(service.consume(request, "apple-state", OAuthProvider.APPLE)).isEmpty();
  }
}
