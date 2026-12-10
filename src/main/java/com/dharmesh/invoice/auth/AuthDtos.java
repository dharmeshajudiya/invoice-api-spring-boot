package com.dharmesh.invoice.auth;

import com.dharmesh.invoice.common.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Request and response payloads of the authentication API. */
public final class AuthDtos {

  private AuthDtos() {}

  public record RegisterRequest(
      @NotBlank @Email @Size(max = 320) String email,
      @NotBlank @Size(min = 12, max = 72) @MaxUtf8Bytes(72) String password) {}

  public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

  public record RefreshRequest(@NotBlank String refreshToken) {}

  public record UserResponse(Long id, String email, Role role, Instant createdAt) {}

  /**
   * @param expiresIn access token lifetime in seconds
   * @param refreshExpiresIn refresh token lifetime in seconds
   */
  public record TokenResponse(
      String tokenType,
      String accessToken,
      long expiresIn,
      String refreshToken,
      long refreshExpiresIn) {}
}
