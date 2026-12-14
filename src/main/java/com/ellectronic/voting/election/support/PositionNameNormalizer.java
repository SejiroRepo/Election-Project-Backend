package com.ellectronic.voting.election.support;

import java.util.Locale;

public final class PositionNameNormalizer {

  private PositionNameNormalizer() {
  }

  public static String normalize(String name) {
    if (name == null) {
      return null;
    }
    return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  public static String displayName(String name) {
    if (name == null) {
      return null;
    }
    return name.trim().replaceAll("\\s+", " ");
  }
}
