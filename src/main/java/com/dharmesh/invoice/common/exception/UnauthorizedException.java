package com.dharmesh.invoice.common.exception;

/** The caller could not be authenticated; mapped to HTTP 401 with the exception message. */
public class UnauthorizedException extends RuntimeException {

  public UnauthorizedException(String message) {
    super(message);
  }
}
