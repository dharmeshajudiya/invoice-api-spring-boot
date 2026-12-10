package com.dharmesh.invoice.common.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT settings. The signing secret has no default: the application refuses to start unless a
 * Base64-encoded key of at least 256 bits is supplied (via the {@code JWT_SECRET} environment
 * variable in deployed environments).
 *
 * @param issuer value of the {@code iss} claim, verified on every request
 * @param secret Base64-encoded HMAC-SHA256 signing key
 * @param accessTokenTtl lifetime of access tokens; keep short, they cannot be revoked
 * @param refreshTokenTtl lifetime of refresh tokens
 */
@Validated
@ConfigurationProperties("app.security.jwt")
public record JwtProperties(
    @NotBlank String issuer,
    @NotBlank String secret,
    @NotNull Duration accessTokenTtl,
    @NotNull Duration refreshTokenTtl) {

  private static final int MIN_KEY_BYTES = 32;

  public JwtProperties {
    if (secret != null && !secret.isBlank()) {
      byte[] key;
      try {
        key = Base64.getDecoder().decode(secret);
      } catch (IllegalArgumentException e) {
        throw new IllegalArgumentException("app.security.jwt.secret must be Base64-encoded", e);
      }
      if (key.length < MIN_KEY_BYTES) {
        throw new IllegalArgumentException(
            "app.security.jwt.secret must decode to at least 256 bits; generate one with"
                + " 'openssl rand -base64 32'");
      }
    }
  }

  public SecretKey secretKey() {
    return new SecretKeySpec(Base64.getDecoder().decode(secret), "HmacSHA256");
  }

  /** Masks the secret so it never ends up in logs or actuator output. */
  @Override
  public String toString() {
    return "JwtProperties[issuer=%s, secret=****, accessTokenTtl=%s, refreshTokenTtl=%s]"
        .formatted(issuer, accessTokenTtl, refreshTokenTtl);
  }
}
