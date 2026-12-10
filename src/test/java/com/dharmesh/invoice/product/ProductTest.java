package com.dharmesh.invoice.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

  @Test
  void normalizesPriceAndTaxRateScale() {
    Product product = new Product("SKU-1", "Widget", new BigDecimal("9.5"), new BigDecimal("21"));

    assertThat(product.getUnitPrice()).isEqualTo(new BigDecimal("9.50"));
    assertThat(product.getTaxRate()).isEqualTo(new BigDecimal("21.00"));
  }

  @Test
  void rejectsNegativeUnitPrice() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new Product("SKU-1", "Widget", new BigDecimal("-0.01"), BigDecimal.ZERO))
        .withMessageContaining("unitPrice");
  }

  @ParameterizedTest
  @ValueSource(strings = {"-1", "100.01"})
  void rejectsTaxRateOutsideZeroToHundred(String taxRate) {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new Product("SKU-1", "Widget", BigDecimal.ONE, new BigDecimal(taxRate)))
        .withMessageContaining("taxRate");
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "100"})
  void acceptsTaxRateBoundaries(String taxRate) {
    Product product = new Product("SKU-1", "Widget", BigDecimal.ONE, new BigDecimal(taxRate));

    assertThat(product.getTaxRate()).isEqualByComparingTo(taxRate);
  }
}
