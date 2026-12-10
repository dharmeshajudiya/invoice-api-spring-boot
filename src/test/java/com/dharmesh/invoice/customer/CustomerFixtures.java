package com.dharmesh.invoice.customer;

import java.time.Instant;
import java.util.Currency;
import org.springframework.test.util.ReflectionTestUtils;

/** Test data builders for the customer feature. */
final class CustomerFixtures {

  static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

  private CustomerFixtures() {}

  static AddressDto addressDto() {
    return new AddressDto("Damrak 1", null, "Amsterdam", "1012 LG", null, "NL");
  }

  static CustomerRequest request() {
    return new CustomerRequest("Acme B.V.", "billing@acme.test", "NL123", addressDto(), "EUR");
  }

  static Customer persisted(long id) {
    Customer customer =
        new Customer(
            "Acme B.V.",
            "billing@acme.test",
            "NL123",
            new Address("Damrak 1", null, "Amsterdam", "1012 LG", null, "NL"),
            Currency.getInstance("EUR"));
    ReflectionTestUtils.setField(customer, "id", id);
    return customer;
  }

  static CustomerResponse response(long id) {
    return new CustomerResponse(
        id, "Acme B.V.", "billing@acme.test", "NL123", addressDto(), "EUR", 0, NOW, NOW);
  }
}
