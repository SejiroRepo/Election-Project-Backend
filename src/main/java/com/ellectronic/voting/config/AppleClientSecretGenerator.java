package com.ellectronic.voting.config;

import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Component
public class AppleClientSecretGenerator {

  public String generate(
    String teamId,
    String keyId,
    String clientId,
    String configuredPrivateKey,
    Clock clock
  ) {
    try {
      String keyContent = configuredPrivateKey.replace("\\n", "\n").trim()
        .replace("-----BEGIN PRIVATE KEY-----", "")
        .replace("-----END PRIVATE KEY-----", "")
        .replaceAll("\\s", "");
      byte[] privateKeyBytes = Base64.getDecoder().decode(keyContent);
      PrivateKey privateKey = KeyFactory.getInstance("EC")
        .generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));
      if (!(privateKey instanceof ECPrivateKey ecPrivateKey)
        || ecPrivateKey.getParams().getCurve().getField().getFieldSize() != 256) {
        throw new IllegalArgumentException("APPLE_PRIVATE_KEY must be an ES256 P-256 private key.");
      }

      Instant issuedAt = Instant.now(clock);
      return Jwts.builder()
        .issuer(teamId)
        .subject(clientId)
        .audience().add("https://appleid.apple.com").and()
        .issuedAt(Date.from(issuedAt))
        .expiration(Date.from(issuedAt.plus(Duration.ofDays(150))))
        .header().keyId(keyId).and()
        .signWith(privateKey, Jwts.SIG.ES256)
        .compact();
    } catch (GeneralSecurityException | IllegalArgumentException exception) {
      throw new IllegalStateException("Could not create the Apple OAuth client secret from APPLE_PRIVATE_KEY.", exception);
    }
  }
}
