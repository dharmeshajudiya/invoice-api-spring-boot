package com.dharmesh.invoice.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.dharmesh.invoice.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** End-to-end authentication with real tokens: register, login, refresh rotation, roles. */
@IntegrationTest
class AuthApiIntegrationTest {

  private static final String PASSWORD = "correct-horse-battery";

  @Autowired private MockMvcTester mvc;
  @Autowired private UserRepository users;
  @Autowired private RefreshTokenRepository refreshTokens;
  @Autowired private PasswordEncoder passwordEncoder;

  @BeforeEach
  void cleanDatabase() {
    refreshTokens.deleteAll();
    users.deleteAll();
  }

  @Test
  void registeredUserCanLoginAndCallProtectedEndpoints() {
    assertThat(register("Jane@Example.test")).hasStatus(HttpStatus.CREATED);
    assertThat(register("jane@example.TEST")).hasStatus(HttpStatus.CONFLICT);

    MvcTestResult login = login("JANE@example.test", PASSWORD);
    assertThat(login).hasStatus(HttpStatus.OK);
    String accessToken = read(login, "$.accessToken");

    assertThat(mvc.get().uri("/api/v1/customers").header("Authorization", "Bearer " + accessToken))
        .hasStatus(HttpStatus.OK);
  }

  @Test
  void wrongPasswordAndUnknownEmailGetTheSameResponse() {
    register("jane@example.test");

    MvcTestResult wrongPassword = login("jane@example.test", "wrong-password-123");
    MvcTestResult unknownUser = login("nobody@example.test", PASSWORD);

    assertThat(wrongPassword).hasStatus(HttpStatus.UNAUTHORIZED);
    assertThat(unknownUser).hasStatus(HttpStatus.UNAUTHORIZED);
    assertThat(body(wrongPassword)).isEqualTo(body(unknownUser));
  }

  @Test
  void refreshRotatesTokensAndReuseRevokesTheWholeSession() {
    register("jane@example.test");
    String firstRefresh = read(login("jane@example.test", PASSWORD), "$.refreshToken");

    MvcTestResult rotated = refresh(firstRefresh);
    assertThat(rotated).hasStatus(HttpStatus.OK);
    String secondRefresh = read(rotated, "$.refreshToken");
    assertThat(secondRefresh).isNotEqualTo(firstRefresh);

    // Replaying the already-used token signals theft: it fails and the newer token dies with it.
    assertThat(refresh(firstRefresh)).hasStatus(HttpStatus.UNAUTHORIZED);
    assertThat(refresh(secondRefresh)).hasStatus(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void rolesFromRealTokensAreEnforced() {
    register("jane@example.test");
    users.save(new User("admin@example.test", passwordEncoder.encode(PASSWORD), Role.ADMIN));
    String accountantToken = read(login("jane@example.test", PASSWORD), "$.accessToken");
    String adminToken = read(login("admin@example.test", PASSWORD), "$.accessToken");
    String product =
        """
        {"sku": "AUTH-1", "name": "Widget", "unitPrice": 10, "taxRate": 21}
        """;

    assertThat(
            mvc.post()
                .uri("/api/v1/products")
                .header("Authorization", "Bearer " + accountantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(product))
        .hasStatus(HttpStatus.FORBIDDEN);
    assertThat(
            mvc.post()
                .uri("/api/v1/products")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(product))
        .hasStatus(HttpStatus.CREATED);
  }

  @Test
  void tamperedTokenIsRejected() {
    register("jane@example.test");
    String token = read(login("jane@example.test", PASSWORD), "$.accessToken");
    String tampered = token.substring(0, token.length() - 4) + "AAAA";

    MvcTestResult result =
        mvc.get().uri("/api/v1/customers").header("Authorization", "Bearer " + tampered).exchange();

    assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
    assertThat(result.getResponse().getHeader("WWW-Authenticate")).contains("invalid_token");
  }

  private MvcTestResult register(String email) {
    return postJson(
        "/api/v1/auth/register",
        "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD));
  }

  private MvcTestResult login(String email, String password) {
    return postJson(
        "/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
  }

  private MvcTestResult refresh(String refreshToken) {
    return postJson("/api/v1/auth/refresh", "{\"refreshToken\":\"%s\"}".formatted(refreshToken));
  }

  private MvcTestResult postJson(String uri, String body) {
    return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
  }

  private static String read(MvcTestResult result, String path) {
    return JsonPath.read(body(result), path);
  }

  private static String body(MvcTestResult result) {
    try {
      return result.getResponse().getContentAsString();
    } catch (UnsupportedEncodingException e) {
      throw new IllegalStateException(e);
    }
  }
}
