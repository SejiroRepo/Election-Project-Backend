package com.ellectronic.voting.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FrontendPropertiesTest {

  @Test
  void normalizesConfiguredFrontendUrlToAnOrigin() {
    FrontendProperties properties = new FrontendProperties(" HTTPS://LOCALHOST:3000/ ");

    assertThat(properties.url()).isEqualTo("https://localhost:3000");
    assertThat(properties.isLoopbackOrigin()).isTrue();
  }

  @Test
  void rejectsMissingOrInvalidFrontendUrls() {
    assertThatThrownBy(() -> new FrontendProperties(" "))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("FRONTEND_URL");
    assertThatThrownBy(() -> new FrontendProperties("javascript:alert(1)"))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("HTTP(S) origin");
    assertThatThrownBy(() -> new FrontendProperties("https://vote.example.com/app"))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("without a path");
  }

  @Test
  void productionProfileRejectsLoopbackFrontendOrigins() {
    StandardEnvironment environment = new StandardEnvironment();
    environment.setActiveProfiles("prod");

    assertThatThrownBy(() -> new SecurityConfig().corsConfigurationSource(
        new FrontendProperties("http://localhost:3000"),
        environment
      ))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("loopback origin");
  }
}
