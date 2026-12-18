package com.ellectronic.voting.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class DashboardCacheConfig {

  public static final String ADMIN_DASHBOARD_CACHE = "adminDashboard";
  public static final String STUDENT_DASHBOARD_CACHE = "studentDashboard";

  @Bean
  public CacheManager cacheManager() {
    CaffeineCacheManager cacheManager = new CaffeineCacheManager(
      ADMIN_DASHBOARD_CACHE,
      STUDENT_DASHBOARD_CACHE
    );
    cacheManager.setCaffeine(Caffeine.newBuilder()
      .expireAfterWrite(Duration.ofMinutes(120))
      .maximumSize(1000));
    return cacheManager;
  }
}
