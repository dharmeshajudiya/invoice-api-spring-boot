package com.dharmesh.invoice.customer;

import jakarta.persistence.Embeddable;
import java.util.Objects;

/**
 * Immutable postal address value object.
 *
 * @param countryCode ISO 3166-1 alpha-2 code, e.g. {@code NL}
 */
@Embeddable
public record Address(
    String line1, String line2, String city, String postalCode, String region, String countryCode) {

  public Address {
    Objects.requireNonNull(line1, "line1 must not be null");
    Objects.requireNonNull(city, "city must not be null");
    Objects.requireNonNull(countryCode, "countryCode must not be null");
  }
}
