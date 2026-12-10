package com.dharmesh.invoice.common.exception;

/** Thrown when creating a resource would violate a uniqueness rule; mapped to HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

  public DuplicateResourceException(String message) {
    super(message);
  }
}
