package com.ellectronic.voting.auth.oauth.web;

import com.ellectronic.voting.auth.oauth.service.OAuthRateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;

@Component
public class OAuthRateLimitFilter extends OncePerRequestFilter {

  private final OAuthRateLimiter rateLimiter;
  private final Clock clock;
  private final int maxAttempts;
  private final long windowMillis;

  public OAuthRateLimitFilter(
    OAuthRateLimiter rateLimiter,
    Clock clock,
    @Value("${app.oauth.rate-limit.max-attempts:20}") String maxAttempts,
    @Value("${app.oauth.rate-limit.window-seconds:60}") String windowSeconds
  ) {
    this.rateLimiter = rateLimiter;
    this.clock = clock;
    this.maxAttempts = parsePositiveInt(maxAttempts, 20, "OAUTH_RATE_LIMIT_MAX_ATTEMPTS");
    this.windowMillis = parsePositiveLong(windowSeconds, 60, "OAUTH_RATE_LIMIT_WINDOW_SECONDS") * 1000L;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    return !path.startsWith(request.getContextPath() + "/oauth2/authorization/")
      && !path.equals(request.getContextPath() + "/api/auth/oauth2/exchange")
      && !path.equals(request.getContextPath() + "/api/auth/oauth2/complete-registration");
  }

  @Override
  protected void doFilterInternal(
    HttpServletRequest request,
    HttpServletResponse response,
    FilterChain filterChain
  ) throws ServletException, IOException {
    String address = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    String operation = request.getRequestURI().contains("/oauth2/authorization/")
      ? "authorize"
      : "exchange";
    if (!rateLimiter.allow(operation + ":" + address, clock.millis(), maxAttempts, windowMillis)) {
      response.setStatus(429);
      response.setHeader("Retry-After", Long.toString(Math.max(1L, windowMillis / 1000L)));
      return;
    }
    filterChain.doFilter(request, response);
  }

  private int parsePositiveInt(String value, int defaultValue, String propertyName) {
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    try {
      int parsed = Integer.parseInt(value.trim());
      if (parsed < 1) {
        throw new IllegalArgumentException(propertyName + " must be greater than zero.");
      }
      return parsed;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(propertyName + " must be a positive integer.", exception);
    }
  }

  private long parsePositiveLong(String value, long defaultValue, String propertyName) {
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    try {
      long parsed = Long.parseLong(value.trim());
      if (parsed < 1) {
        throw new IllegalArgumentException(propertyName + " must be greater than zero.");
      }
      return parsed;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(propertyName + " must be a positive integer.", exception);
    }
  }
}
