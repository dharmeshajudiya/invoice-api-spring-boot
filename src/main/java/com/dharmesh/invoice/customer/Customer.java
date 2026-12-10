package com.dharmesh.invoice.customer;

import com.dharmesh.invoice.common.persistence.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Currency;
import java.util.Objects;

/** A party that invoices are issued to. */
@Entity
@Table(name = "customers")
public class Customer extends BaseEntity {

  @Column(nullable = false, length = 200)
  private String name;

  @Column(nullable = false, length = 320)
  private String email;

  @Column(name = "tax_id", length = 50)
  private String taxId;

  @Embedded
  @AttributeOverride(name = "line1", column = @Column(name = "billing_line1"))
  @AttributeOverride(name = "line2", column = @Column(name = "billing_line2"))
  @AttributeOverride(name = "city", column = @Column(name = "billing_city"))
  @AttributeOverride(name = "postalCode", column = @Column(name = "billing_postal_code"))
  @AttributeOverride(name = "region", column = @Column(name = "billing_region"))
  @AttributeOverride(name = "countryCode", column = @Column(name = "billing_country"))
  private Address billingAddress;

  /** Default currency for this customer's invoices. */
  @Column(nullable = false, length = 3)
  private Currency currency;

  protected Customer() {
    // for JPA
  }

  public Customer(
      String name, String email, String taxId, Address billingAddress, Currency currency) {
    setName(name);
    setEmail(email);
    setTaxId(taxId);
    setBillingAddress(billingAddress);
    setCurrency(currency);
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = Objects.requireNonNull(name, "name must not be null");
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = Objects.requireNonNull(email, "email must not be null");
  }

  public String getTaxId() {
    return taxId;
  }

  public void setTaxId(String taxId) {
    this.taxId = taxId;
  }

  public Address getBillingAddress() {
    return billingAddress;
  }

  public void setBillingAddress(Address billingAddress) {
    this.billingAddress = Objects.requireNonNull(billingAddress, "billingAddress must not be null");
  }

  public Currency getCurrency() {
    return currency;
  }

  public void setCurrency(Currency currency) {
    this.currency = Objects.requireNonNull(currency, "currency must not be null");
  }
}
