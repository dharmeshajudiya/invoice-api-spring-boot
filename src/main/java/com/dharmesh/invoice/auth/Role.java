package com.dharmesh.invoice.auth;

/** Application roles. Exposed to Spring Security as {@code ROLE_<name>} authorities. */
public enum Role {
  /** Full access, including deleting customers and managing the product catalog. */
  ADMIN,
  /** Day-to-day invoicing: customers and invoices, read-only product catalog. */
  ACCOUNTANT
}
