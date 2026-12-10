package com.dharmesh.invoice.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.auth.AuthDtos.TokenResponse;
import com.dharmesh.invoice.auth.AuthDtos.UserResponse;
import com.dharmesh.invoice.support.WebMvcSliceTest;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcSliceTest(AuthController.class)
class AuthControllerTest {

  private static final TokenResponse TOKENS =
      new TokenResponse("Bearer", "access", 900, "refresh", 604800);

  @Autowired private MockMvcTester mvc;
  @MockitoBean private AuthService service;

  @Test
  void registerIsPublicAndReturns201() {
    when(service.register(any()))
        .thenReturn(new UserResponse(1L, "jane@example.test", Role.ACCOUNTANT, Instant.now()));

    MvcTestResult result =
        post(
            "/api/v1/auth/register",
            "{\"email\":\"jane@example.test\",\"password\":\"%s\"}",
            "a-long-password");

    assertThat(result).hasStatus(HttpStatus.CREATED);
    assertThat(result).bodyJson().extractingPath("$.role").isEqualTo("ACCOUNTANT");
    assertThat(result).bodyJson().extractingPath("$.id").isNotNull();
  }

  @Test
  void registerRejectsShortPassword() {
    assertThat(
            post(
                "/api/v1/auth/register",
                "{\"email\":\"jane@example.test\",\"password\":\"%s\"}",
                "short"))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.errors[0].field")
        .isEqualTo("password");
    verifyNoInteractions(service);
  }

  @Test
  void registerRejectsPasswordOverBcryptByteLimit() {
    String multiByte = "é".repeat(40); // 40 characters, 80 UTF-8 bytes

    assertThat(
            post(
                "/api/v1/auth/register",
                "{\"email\":\"jane@example.test\",\"password\":\"%s\"}",
                multiByte))
        .hasStatus(HttpStatus.BAD_REQUEST);
    verifyNoInteractions(service);
  }

  @Test
  void loginReturnsTokensThatMustNotBeCached() {
    when(service.login(any())).thenReturn(TOKENS);

    MvcTestResult result =
        post("/api/v1/auth/login", "{\"email\":\"jane@example.test\",\"password\":\"%s\"}", "pw");

    assertThat(result).hasStatus(HttpStatus.OK).hasHeader("Cache-Control", "no-store");
    assertThat(result).bodyJson().extractingPath("$.tokenType").isEqualTo("Bearer");
    assertThat(result).bodyJson().extractingPath("$.expiresIn").asNumber().isEqualTo(900);
  }

  @Test
  void loginWithBadCredentialsReturns401ProblemDetail() {
    when(service.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));

    MvcTestResult result =
        post("/api/v1/auth/login", "{\"email\":\"jane@example.test\",\"password\":\"%s\"}", "x");

    assertThat(result)
        .hasStatus(HttpStatus.UNAUTHORIZED)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo("Invalid email or password.");
  }

  @Test
  void refreshWithInvalidTokenReturns401() {
    when(service.refresh("stale")).thenThrow(new InvalidRefreshTokenException());

    assertThat(post("/api/v1/auth/refresh", "{\"refreshToken\":\"%s\"}", "stale"))
        .hasStatus(HttpStatus.UNAUTHORIZED)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo("The refresh token is invalid, expired or has been revoked.");
  }

  private MvcTestResult post(String uri, String template, String value) {
    return mvc.post()
        .uri(uri)
        .contentType(MediaType.APPLICATION_JSON)
        .content(template.formatted(value))
        .exchange();
  }
}
