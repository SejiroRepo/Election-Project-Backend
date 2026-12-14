package com.ellectronic.voting.election.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryNameNormalizerTest {

  @Test
  void trimsAndUppercasesCategoryNames() {
    assertThat(CategoryNameNormalizer.normalize("  governorship  ")).isEqualTo("GOVERNORSHIP");
    assertThat(CategoryNameNormalizer.normalize("senatorial   race")).isEqualTo("SENATORIAL RACE");
    assertThat(CategoryNameNormalizer.normalize(null)).isNull();
  }
}