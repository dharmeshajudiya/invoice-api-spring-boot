package com.dharmesh.invoice.auth;

import com.dharmesh.invoice.common.exception.UnauthorizedException;

/**
 * The presented refresh token is unknown, expired or already used; mapped to HTTP 401. The reason
 * is deliberately not distinguished in the response.
 */
public class InvalidRefreshTokenException extends UnauthorizedException {

  public InvalidRefreshTokenException() {
    super("The refresh token is invalid, expired or has been revoked.");
  }
}
