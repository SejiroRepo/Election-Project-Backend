package com.ellectronic.voting.system.enums;

import com.ellectronic.voting.common.exception.BusinessRuleException;

import java.util.Locale;
import java.util.Optional;

public enum SystemSettingKey {

  MAINTENANCE_MODE(
    ValueType.BOOLEAN,
    "false",
    "When enabled, blocks non-administrative requests with HTTP 503 while preserving health checks and administrator access."
  ),
  MAINTENANCE_MESSAGE(
    ValueType.STRING,
    "The voting platform is temporarily under maintenance. Please try again later.",
    "Message returned to users while maintenance mode is active."
  ),
  STUDENT_REGISTRATION_ENABLED(
    ValueType.BOOLEAN,
    "true",
    "Controls whether new student account registrations are currently enabled."
  ),
  CONTESTANT_APPLICATIONS_ENABLED(
    ValueType.BOOLEAN,
    "true",
    "Controls whether eligible students can submit new contestant applications."
  ),
  ELECTION_ANNOUNCEMENTS_ENABLED(
    ValueType.BOOLEAN,
    "true",
    "Controls whether administrators can publish new audience announcements."
  );

  public enum ValueType {
    BOOLEAN,
    STRING
  }

  private static final int MAX_STRING_LENGTH = 300;

  private final ValueType valueType;
  private final String defaultValue;
  private final String description;

  SystemSettingKey(ValueType valueType, String defaultValue, String description) {
    this.valueType = valueType;
    this.defaultValue = defaultValue;
    this.description = description;
  }

  public ValueType valueType() {
    return valueType;
  }

  public String defaultValue() {
    return defaultValue;
  }

  public String description() {
    return description;
  }

  public String validateAndNormalize(String rawValue) {
    if (rawValue == null || rawValue.isBlank()) {
      throw new BusinessRuleException("Setting value is required.");
    }

    String trimmed = rawValue.trim();
    return switch (valueType) {
      case BOOLEAN -> {
        String normalized = trimmed.toLowerCase(Locale.ROOT);
        if (!"true".equals(normalized) && !"false".equals(normalized)) {
          throw new BusinessRuleException("Setting '" + name() + "' must be 'true' or 'false'.");
        }
        yield normalized;
      }
      case STRING -> {
        if (trimmed.length() > MAX_STRING_LENGTH) {
          throw new BusinessRuleException(
            "Setting '" + name() + "' must not exceed " + MAX_STRING_LENGTH + " characters."
          );
        }
        yield trimmed;
      }
    };
  }

  public static Optional<SystemSettingKey> fromKey(String rawKey) {
    if (rawKey == null || rawKey.isBlank()) {
      return Optional.empty();
    }
    String normalized = rawKey.trim().toUpperCase(Locale.ROOT);
    for (SystemSettingKey candidate : values()) {
      if (candidate.name().equals(normalized)) {
        return Optional.of(candidate);
      }
    }
    return Optional.empty();
  }
}
