package com.ellectronic.voting.auth.oauth.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class OAuthRateLimiter {

  private final Cache<String, Window> windows = Caffeine.newBuilder()
    .maximumSize(20_000)
    .expireAfterAccess(Duration.ofHours(1))
    .build();

  public boolean allow(String key, long nowMillis, int maxAttempts, long windowMillis) {
    AtomicBoolean allowed = new AtomicBoolean();
    windows.asMap().compute(key, (ignored, current) -> {
      if (current == null || nowMillis - current.startedAtMillis >= windowMillis) {
        allowed.set(true);
        return new Window(nowMillis, 1);
      }
      if (current.attempts >= maxAttempts) {
        allowed.set(false);
        return current;
      }
      current.attempts++;
      allowed.set(true);
      return current;
    });
    return allowed.get();
  }

  private static final class Window {
    private final long startedAtMillis;
    private int attempts;

    private Window(long startedAtMillis, int attempts) {
      this.startedAtMillis = startedAtMillis;
      this.attempts = attempts;
    }
  }
}
