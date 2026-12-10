package com.dharmesh.invoice.product;

import com.dharmesh.invoice.common.money.Money;
import com.dharmesh.invoice.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;

/** A sellable item with a net unit price and the tax rate applied to it. */
@Entity
@Table(name = "products")
public class Product extends BaseEntity {

  private static final int TAX_RATE_SCALE = 2;
  private static final BigDecimal MAX_TAX_RATE = new BigDecimal("100");

  @Column(nullable = false, length = 64, unique = true)
  private String sku;

  @Column(nullable = false, length = 200)
  private String name;

  /** Net price per unit, at {@link Money#SCALE}. */
  @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
  private BigDecimal unitPrice;

  /** Tax rate as a percentage between 0 and 100, e.g. {@code 21.00}. */
  @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
  private BigDecimal taxRate;

  protected Product() {
    // for JPA
  }

  public Product(String sku, String name, BigDecimal unitPrice, BigDecimal taxRate) {
    this.sku = Objects.requireNonNull(sku, "sku must not be null");
    setName(name);
    setUnitPrice(unitPrice);
    setTaxRate(taxRate);
  }

  /** The SKU is the product's business key and cannot change once created. */
  public String getSku() {
    return sku;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = Objects.requireNonNull(name, "name must not be null");
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public void setUnitPrice(BigDecimal unitPrice) {
    BigDecimal normalized = Money.normalize(unitPrice);
    if (normalized.signum() < 0) {
      throw new IllegalArgumentException("unitPrice must not be negative");
    }
    this.unitPrice = normalized;
  }

  public BigDecimal getTaxRate() {
    return taxRate;
  }

  public void setTaxRate(BigDecimal taxRate) {
    BigDecimal normalized =
        Objects.requireNonNull(taxRate, "taxRate must not be null")
            .setScale(TAX_RATE_SCALE, Money.ROUNDING);
    if (normalized.signum() < 0 || normalized.compareTo(MAX_TAX_RATE) > 0) {
      throw new IllegalArgumentException("taxRate must be between 0 and 100");
    }
    this.taxRate = normalized;
  }
}
