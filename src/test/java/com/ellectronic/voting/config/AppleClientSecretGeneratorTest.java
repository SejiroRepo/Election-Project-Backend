package com.ellectronic.voting.config;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class AppleClientSecretGeneratorTest {

  @Test
  void generatesExpiringEs256ClientSecretWithAppleClaims() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
    generator.initialize(new ECGenParameterSpec("secp256r1"));
    KeyPair keyPair = generator.generateKeyPair();
    String pem = "-----BEGIN PRIVATE KEY-----\n"
      + Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(keyPair.getPrivate().getEncoded())
      + "\n-----END PRIVATE KEY-----";
    Clock clock = Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC);

    String clientSecret = new AppleClientSecretGenerator().generate(
      "TEAM-ID",
      "KEY-ID",
      "service.client",
      pem,
      clock
    );
    var claims = Jwts.parser()
      .verifyWith(keyPair.getPublic())
      .build()
      .parseSignedClaims(clientSecret);

    assertThat(claims.getHeader().getAlgorithm()).isEqualTo("ES256");
    assertThat(claims.getHeader().getKeyId()).isEqualTo("KEY-ID");
    assertThat(claims.getPayload().getIssuer()).isEqualTo("TEAM-ID");
    assertThat(claims.getPayload().getSubject()).isEqualTo("service.client");
    assertThat(claims.getPayload().getAudience()).containsExactly("https://appleid.apple.com");
    assertThat(claims.getPayload().getExpiration().toInstant())
      .isEqualTo(clock.instant().plus(Duration.ofDays(150)));
  }
}
