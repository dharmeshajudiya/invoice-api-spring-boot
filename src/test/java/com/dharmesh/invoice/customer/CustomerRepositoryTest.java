package com.dharmesh.invoice.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.dharmesh.invoice.support.JpaRepositoryTest;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@JpaRepositoryTest
class CustomerRepositoryTest {

  private static final Currency EUR = Currency.getInstance("EUR");

  @Autowired private CustomerRepository customers;
  @Autowired private TestEntityManager em;

  @Test
  void persistsCustomerWithEmbeddedAddressAndAuditFields() {
    Address address = new Address("Damrak 1", "Floor 2", "Amsterdam", "1012 LG", null, "NL");
    Long id =
        customers
            .saveAndFlush(new Customer("Acme B.V.", "billing@acme.test", "NL123", address, EUR))
            .getId();
    em.clear();

    Customer found = customers.findById(id).orElseThrow();

    assertThat(found.getName()).isEqualTo("Acme B.V.");
    assertThat(found.getEmail()).isEqualTo("billing@acme.test");
    assertThat(found.getTaxId()).isEqualTo("NL123");
    assertThat(found.getBillingAddress()).isEqualTo(address);
    assertThat(found.getCurrency()).isEqualTo(EUR);
    assertThat(found.getVersion()).isZero();
    assertThat(found.getCreatedAt()).isNotNull();
    assertThat(found.getUpdatedAt()).isEqualTo(found.getCreatedAt());
  }

  @Test
  void rejectsLowercaseCountryCode() {
    Address invalid = new Address("Main St 1", null, "Springfield", null, null, "nl");

    assertThatExceptionOfType(DataIntegrityViolationException.class)
        .isThrownBy(() ->
            customers.saveAndFlush(
                new Customer("Bad Country", "x@example.test", null, invalid, EUR)))
        .withMessageContaining("ck_customers_billing_country");
  }

  @Test
  void entitiesWithSameIdAreEqual() {
    Address address = new Address("Main St 1", null, "Springfield", null, null, "US");
    Customer saved =
        customers.saveAndFlush(new Customer("Same", "same@example.test", null, address, EUR));
    em.clear();

    Customer reloaded = customers.findById(saved.getId()).orElseThrow();

    assertThat(reloaded).isEqualTo(saved).hasSameHashCodeAs(saved).isNotSameAs(saved);
  }
}
