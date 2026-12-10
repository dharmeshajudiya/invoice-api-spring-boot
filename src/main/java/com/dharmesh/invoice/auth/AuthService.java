package com.dharmesh.invoice.auth;

import com.dharmesh.invoice.auth.AuthDtos.LoginRequest;
import com.dharmesh.invoice.auth.AuthDtos.RegisterRequest;
import com.dharmesh.invoice.auth.AuthDtos.TokenResponse;
import com.dharmesh.invoice.auth.AuthDtos.UserResponse;
import com.dharmesh.invoice.common.exception.DuplicateResourceException;
import com.dharmesh.invoice.common.security.JwtProperties;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private final UserRepository users;
  private final RefreshTokenRepository refreshTokens;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final AccessTokenIssuer accessTokens;
  private final JwtProperties jwtProperties;
  private final Clock clock;

  AuthService(
      UserRepository users,
      RefreshTokenRepository refreshTokens,
      PasswordEncoder passwordEncoder,
      AuthenticationManager authenticationManager,
      AccessTokenIssuer accessTokens,
      JwtProperties jwtProperties,
      Clock clock) {
    this.users = users;
    this.refreshTokens = refreshTokens;
    this.passwordEncoder = passwordEncoder;
    this.authenticationManager = authenticationManager;
    this.accessTokens = accessTokens;
    this.jwtProperties = jwtProperties;
    this.clock = clock;
  }

  /**
   * Self-service sign-up. New accounts always get the least-privileged role; administrators are
   * provisioned out of band, never through a public endpoint.
   */
  @Transactional
  public UserResponse register(RegisterRequest request) {
    String email = User.normalizeEmail(request.email());
    if (users.existsByEmail(email)) {
      throw new DuplicateResourceException("An account with this email already exists");
    }
    User user =
        users.save(new User(email, passwordEncoder.encode(request.password()), Role.ACCOUNTANT));
    return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.getCreatedAt());
  }

  /** Verifies credentials; throws {@code BadCredentialsException} (401) on failure. */
  @Transactional
  public TokenResponse login(LoginRequest request) {
    Authentication authentication =
        authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                request.email(), request.password()));
    User user = ((UserPrincipal) authentication.getPrincipal()).user();
    return issueTokens(user);
  }

  /**
   * Exchanges a refresh token for a new token pair and revokes the presented one (rotation). If an
   * already-revoked token is presented, it may have been stolen, so every active session of that
   * user is revoked. That revocation must survive the exception, hence {@code noRollbackFor}.
   */
  @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
  public TokenResponse refresh(String rawRefreshToken) {
    Instant now = clock.instant();
    RefreshToken token =
        refreshTokens
            .findByTokenHashForUpdate(RefreshTokens.hash(rawRefreshToken))
            .orElseThrow(InvalidRefreshTokenException::new);

    if (token.isRevoked()) {
      User user = token.getUser();
      int revoked = refreshTokens.revokeAllActive(user, now);
      log.warn(
          "Refresh token reuse detected for user {}; revoked {} active token(s)",
          user.getId(),
          revoked);
      throw new InvalidRefreshTokenException();
    }
    if (token.isExpired(now)) {
      throw new InvalidRefreshTokenException();
    }

    token.revoke(now);
    return issueTokens(token.getUser());
  }

  private TokenResponse issueTokens(User user) {
    String refreshToken = RefreshTokens.generate();
    refreshTokens.save(
        new RefreshToken(
            user,
            RefreshTokens.hash(refreshToken),
            clock.instant().plus(jwtProperties.refreshTokenTtl())));
    return new TokenResponse(
        "Bearer",
        accessTokens.issue(user),
        jwtProperties.accessTokenTtl().toSeconds(),
        refreshToken,
        jwtProperties.refreshTokenTtl().toSeconds());
  }
}
