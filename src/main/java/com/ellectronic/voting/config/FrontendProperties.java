package com.ellectronic.voting.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.Locale;

@ConfigurationProperties(prefix = "app.frontend")
public record FrontendProperties(String url) {

  public FrontendProperties {
    if (url == null || url.isBlank()) {
      throw new IllegalArgumentException("FRONTEND_URL must be configured.");
    }

    URI origin;
    try {
      origin = URI.create(url.trim());
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("FRONTEND_URL must be a valid HTTP(S) origin.", exception);
    }

    String scheme = origin.getScheme();
    int port = origin.getPort();
    if (scheme == null
      || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
      || origin.getHost() == null
      || origin.getUserInfo() != null
      || (origin.getPath() != null && !origin.getPath().isEmpty() && !origin.getPath().equals("/"))
      || origin.getQuery() != null
      || origin.getFragment() != null
      || port == 0
      || port > 65535) {
      throw new IllegalArgumentException("FRONTEND_URL must be a valid HTTP(S) origin without a path.");
    }

    url = scheme.toLowerCase(Locale.ROOT) + "://" + origin.getRawAuthority().toLowerCase(Locale.ROOT);
  }

  public boolean isLoopbackOrigin() {
    String host = URI.create(url).getHost();
    if (host == null) {
      return false;
    }

    String normalizedHost = host.toLowerCase(Locale.ROOT);
    return normalizedHost.equals("localhost")
      || normalizedHost.endsWith(".localhost")
      || normalizedHost.equals("::1")
      || normalizedHost.equals("[::1]")
      || normalizedHost.startsWith("127.");
  }
}
