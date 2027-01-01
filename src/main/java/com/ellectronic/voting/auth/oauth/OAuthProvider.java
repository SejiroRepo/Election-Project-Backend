package com.ellectronic.voting.auth.oauth;

public enum OAuthProvider {
  GOOGLE,
  APPLE;

  public static OAuthProvider fromRegistrationId(String registrationId) {
    return OAuthProvider.valueOf(registrationId.toUpperCase(java.util.Locale.ROOT));
  }
}
