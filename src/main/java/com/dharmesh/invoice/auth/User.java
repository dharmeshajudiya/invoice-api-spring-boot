package com.dharmesh.invoice.auth;

import com.dharmesh.invoice.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;

/** An application user who signs in with email and password. */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

  @Column(nullable = false, length = 320, unique = true)
  private String email;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Role role;

  protected User() {
    // for JPA
  }

  public User(String email, String passwordHash, Role role) {
    this.email = normalizeEmail(email);
    this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
    this.role = Objects.requireNonNull(role, "role must not be null");
  }

  /** Emails are compared case-insensitively, so they are always stored trimmed and lower-case. */
  public static String normalizeEmail(String email) {
    return Objects.requireNonNull(email, "email must not be null").strip().toLowerCase(Locale.ROOT);
  }

  public String getEmail() {
    return email;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public Role getRole() {
    return role;
  }
}
