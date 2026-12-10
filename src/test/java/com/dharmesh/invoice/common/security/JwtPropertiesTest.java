package com.dharmesh.invoice.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

  private static final String KEY_256 = Base64.getEncoder().encodeToString(new byte[32]);

  @Test
  void acceptsKeyOfAtLeast256Bits() {
    JwtProperties properties = properties(KEY_256);

    assertThat(properties.secretKey().getEncoded()).hasSize(32);
    assertThat(properties.secretKey().getAlgorithm()).isEqualTo("HmacSHA256");
  }

  @Test
  void rejectsShortKey() {
    String key128 = Base64.getEncoder().encodeToString(new byte[16]);

    assertThatIllegalArgumentException()
        .isThrownBy(() -> properties(key128))
        .withMessageContaining("at least 256 bits");
  }

  @Test
  void rejectsNonBase64Key() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> properties("not base64 !!"))
        .withMessageContaining("Base64");
  }

  @Test
  void toStringNeverExposesSecret() {
    assertThat(properties(KEY_256).toString()).doesNotContain(KEY_256).contains("secret=****");
  }

  private static JwtProperties properties(String secret) {
    return new JwtProperties("invoice-api", secret, Duration.ofMinutes(15), Duration.ofDays(7));
  }
}
