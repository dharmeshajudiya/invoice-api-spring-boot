package com.dharmesh.invoice.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.auth.AuthDtos.RegisterRequest;
import com.dharmesh.invoice.auth.AuthDtos.TokenResponse;
import com.dharmesh.invoice.auth.AuthDtos.UserResponse;
import com.dharmesh.invoice.common.exception.DuplicateResourceException;
import com.dharmesh.invoice.common.security.JwtProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  private static final Instant NOW = Instant.parse("2026-03-01T12:00:00Z");
  private static final JwtProperties JWT =
      new JwtProperties(
          "invoice-api",
          Base64.getEncoder().encodeToString(new byte[32]),
          Duration.ofMinutes(15),
          Duration.ofDays(7));

  @Mock private UserRepository users;
  @Mock private RefreshTokenRepository refreshTokens;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private AuthenticationManager authenticationManager;
  @Mock private AccessTokenIssuer accessTokens;

  private AuthService service;

  @BeforeEach
  void setUp() {
    service =
        new AuthService(
            users,
            refreshTokens,
            passwordEncoder,
            authenticationManager,
            accessTokens,
            JWT,
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void registerNormalizesEmailHashesPasswordAndAssignsAccountantRole() {
    when(passwordEncoder.encode("correct horse battery")).thenReturn("{bcrypt}hash");
    when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

    UserResponse response =
        service.register(new RegisterRequest("  Jane@Example.TEST ", "correct horse battery"));

    ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
    verify(users).save(saved.capture());
    assertThat(saved.getValue().getEmail()).isEqualTo("jane@example.test");
    assertThat(saved.getValue().getPasswordHash()).isEqualTo("{bcrypt}hash");
    assertThat(response.role()).isEqualTo(Role.ACCOUNTANT);
  }

  @Test
  void registerRejectsExistingEmailCaseInsensitively() {
    when(users.existsByEmail("jane@example.test")).thenReturn(true);

    assertThatExceptionOfType(DuplicateResourceException.class)
        .isThrownBy(
            () -> service.register(new RegisterRequest("JANE@example.test", "long-password-1")));
    verify(users, never()).save(any());
  }

  @Test
  void refreshRotatesValidToken() {
    User user = new User("jane@example.test", "hash", Role.ACCOUNTANT);
    RefreshToken current = new RefreshToken(user, "h", NOW.plus(Duration.ofDays(1)));
    when(refreshTokens.findByTokenHashForUpdate(RefreshTokens.hash("raw")))
        .thenReturn(Optional.of(current));
    when(accessTokens.issue(user)).thenReturn("access-jwt");

    TokenResponse response = service.refresh("raw");

    assertThat(current.isRevoked()).isTrue();
    assertThat(response.accessToken()).isEqualTo("access-jwt");
    assertThat(response.refreshToken()).isNotEqualTo("raw").hasSizeGreaterThanOrEqualTo(43);
    assertThat(response.expiresIn()).isEqualTo(900);
    ArgumentCaptor<RefreshToken> issued = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokens).save(issued.capture());
    assertThat(issued.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
  }

  @Test
  void refreshWithUnknownTokenFails() {
    when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.empty());

    assertThatExceptionOfType(InvalidRefreshTokenException.class)
        .isThrownBy(() -> service.refresh("unknown"));
  }

  @Test
  void refreshWithExpiredTokenFails() {
    User user = new User("jane@example.test", "hash", Role.ACCOUNTANT);
    RefreshToken expired = new RefreshToken(user, "h", NOW);
    when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(expired));

    assertThatExceptionOfType(InvalidRefreshTokenException.class)
        .isThrownBy(() -> service.refresh("raw"));
    verify(refreshTokens, never()).save(any());
  }

  @Test
  void reusingRevokedTokenRevokesAllSessionsOfThatUser() {
    User user = new User("jane@example.test", "hash", Role.ACCOUNTANT);
    RefreshToken used = new RefreshToken(user, "h", NOW.plus(Duration.ofDays(1)));
    used.revoke(NOW.minusSeconds(60));
    when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(used));

    assertThatExceptionOfType(InvalidRefreshTokenException.class)
        .isThrownBy(() -> service.refresh("raw"));
    verify(refreshTokens).revokeAllActive(user, NOW);
    verify(refreshTokens, never()).save(any());
  }
}
