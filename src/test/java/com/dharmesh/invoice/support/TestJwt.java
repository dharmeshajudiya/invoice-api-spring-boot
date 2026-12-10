package com.dharmesh.invoice.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Authenticates MockMvc requests as a JWT-bearing user without minting a real token. */
public final class TestJwt {

  private TestJwt() {}

  public static RequestPostProcessor admin() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
  }

  public static RequestPostProcessor accountant() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"));
  }
}
