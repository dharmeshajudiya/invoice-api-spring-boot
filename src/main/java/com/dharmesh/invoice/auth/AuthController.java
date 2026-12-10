package com.dharmesh.invoice.auth;

import com.dharmesh.invoice.auth.AuthDtos.LoginRequest;
import com.dharmesh.invoice.auth.AuthDtos.RefreshRequest;
import com.dharmesh.invoice.auth.AuthDtos.RegisterRequest;
import com.dharmesh.invoice.auth.AuthDtos.TokenResponse;
import com.dharmesh.invoice.auth.AuthDtos.UserResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@SecurityRequirements // public endpoints: no bearer token required
public class AuthController {

  private final AuthService service;

  public AuthController(AuthService service) {
    this.service = service;
  }

  @PostMapping("/register")
  public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(service.register(request));
  }

  @PostMapping("/login")
  public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
    return noStore(service.login(request));
  }

  @PostMapping("/refresh")
  public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
    return noStore(service.refresh(request.refreshToken()));
  }

  /** Token responses must never be cached (RFC 6749 section 5.1). */
  private static ResponseEntity<TokenResponse> noStore(TokenResponse body) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
  }
}
