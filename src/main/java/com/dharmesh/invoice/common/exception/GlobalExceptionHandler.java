package com.dharmesh.invoice.common.exception;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates exceptions into RFC 9457 {@link ProblemDetail} responses.
 *
 * <p>Spring MVC's own exceptions (malformed JSON, unsupported media type, unknown routes, ...) are
 * handled by {@link ResponseEntityExceptionHandler}. Domain and persistence exceptions are mapped
 * here. Unexpected errors are logged and answered with a generic message so internal details never
 * reach the client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /** A single invalid input value, exposed under the {@code errors} problem property. */
  public record FieldViolation(String field, String message) {}

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail problem = ex.getBody();
    problem.setTitle("Validation failed");
    problem.setDetail("The request contains invalid values.");
    List<FieldViolation> violations =
        Stream.concat(
                ex.getBindingResult().getFieldErrors().stream()
                    .map(e -> new FieldViolation(e.getField(), e.getDefaultMessage())),
                ex.getBindingResult().getGlobalErrors().stream()
                    .map(e -> new FieldViolation(e.getObjectName(), e.getDefaultMessage())))
            .sorted(
                Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message))
            .toList();
    problem.setProperty("errors", violations);
    return handleExceptionInternal(ex, problem, headers, status, request);
  }

  /**
   * Covers failed logins and missing/invalid bearer tokens (the latter forwarded by the security
   * entry point). Token decoding errors are not echoed back: they can reveal validation details.
   */
  @ExceptionHandler(AuthenticationException.class)
  ProblemDetail handleAuthentication(AuthenticationException ex) {
    String detail =
        ex instanceof BadCredentialsException
            ? "Invalid email or password."
            : "A valid bearer token is required to access this resource.";
    return problem(HttpStatus.UNAUTHORIZED, "Unauthorized", detail);
  }

  @ExceptionHandler(UnauthorizedException.class)
  ProblemDetail handleUnauthorized(UnauthorizedException ex) {
    return problem(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage());
  }

  /** Raised by URL rules and by {@code @PreAuthorize} on controller methods. */
  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail handleAccessDenied(AccessDeniedException ex) {
    return problem(
        HttpStatus.FORBIDDEN, "Forbidden", "You do not have permission to perform this action.");
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  ProblemDetail handleNotFound(ResourceNotFoundException ex) {
    return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
  }

  @ExceptionHandler(DuplicateResourceException.class)
  ProblemDetail handleDuplicate(DuplicateResourceException ex) {
    return problem(HttpStatus.CONFLICT, "Duplicate resource", ex.getMessage());
  }

  @ExceptionHandler(OptimisticLockingFailureException.class)
  ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex) {
    log.info("Optimistic locking conflict: {}", ex.getMessage());
    return problem(
        HttpStatus.CONFLICT,
        "Concurrent modification",
        "The resource was modified by another request. Reload it and try again.");
  }

  /** Last line of defence for constraint violations that slipped past service-level checks. */
  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
    log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
    return problem(
        HttpStatus.CONFLICT, "Data conflict", "The request conflicts with existing data.");
  }

  /** Raised by Spring Data when a {@code sort} parameter names a non-existent property. */
  @ExceptionHandler(PropertyReferenceException.class)
  ProblemDetail handleUnknownProperty(PropertyReferenceException ex) {
    return problem(
        HttpStatus.BAD_REQUEST,
        "Invalid sort property",
        "Unknown property '%s'.".formatted(ex.getPropertyName()));
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex) {
    log.error("Unhandled exception", ex);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", "An unexpected error occurred.");
  }

  private static ProblemDetail problem(HttpStatus status, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    return problem;
  }
}
