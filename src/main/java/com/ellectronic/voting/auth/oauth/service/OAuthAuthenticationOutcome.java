package com.ellectronic.voting.auth.oauth.service;

public record OAuthAuthenticationOutcome(
  String handoffCode,
  String registrationCode,
  boolean registrationPending
) {

  public static OAuthAuthenticationOutcome authenticated(String handoffCode) {
    return new OAuthAuthenticationOutcome(handoffCode, null, false);
  }

  public static OAuthAuthenticationOutcome pendingRegistration(String registrationCode) {
    return new OAuthAuthenticationOutcome(null, registrationCode, true);
  }
}
