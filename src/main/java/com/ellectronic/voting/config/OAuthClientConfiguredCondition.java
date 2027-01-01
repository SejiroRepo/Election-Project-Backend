package com.ellectronic.voting.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

import java.util.List;

public class OAuthClientConfiguredCondition implements Condition {

  private static final List<String> CLIENT_IDS = List.of(
    "app.oauth.google.client-id",
    "app.oauth.apple.client-id"
  );

  @Override
  public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
    Environment environment = context.getEnvironment();
    return CLIENT_IDS.stream()
      .map(environment::getProperty)
      .anyMatch(value -> value != null && !value.isBlank());
  }
}
