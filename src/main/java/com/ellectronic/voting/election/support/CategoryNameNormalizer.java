package com.ellectronic.voting.election.support;

import java.util.Locale;

public final class CategoryNameNormalizer {

  private CategoryNameNormalizer() {
  }

  public static String normalize(String name) {
    if (name == null) {
      return null;
    }
    return name.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
  }
}