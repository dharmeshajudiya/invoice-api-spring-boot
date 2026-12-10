package com.dharmesh.invoice.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.dharmesh.invoice.support.JpaRepositoryTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@JpaRepositoryTest
class ProductRepositoryTest {

  @Autowired private ProductRepository products;
  @Autowired private TestEntityManager em;

  @Test
  void persistsAndFindsBySku() {
    products.saveAndFlush(
        new Product("WID-001", "Widget", new BigDecimal("19.99"), new BigDecimal("21.00")));
    em.clear();

    Product found = products.findBySku("WID-001").orElseThrow();

    assertThat(found.getId()).isNotNull();
    assertThat(found.getName()).isEqualTo("Widget");
    assertThat(found.getUnitPrice()).isEqualTo(new BigDecimal("19.99"));
    assertThat(found.getTaxRate()).isEqualTo(new BigDecimal("21.00"));
    assertThat(found.getCreatedAt()).isNotNull();
    assertThat(found.getUpdatedAt()).isNotNull();
    assertThat(products.existsBySku("WID-001")).isTrue();
    assertThat(products.existsBySku("UNKNOWN")).isFalse();
  }

  @Test
  void enforcesUniqueSku() {
    products.saveAndFlush(new Product("DUP-1", "First", BigDecimal.TEN, BigDecimal.ZERO));

    assertThatExceptionOfType(DataIntegrityViolationException.class)
        .isThrownBy(() ->
            products.saveAndFlush(new Product("DUP-1", "Second", BigDecimal.ONE, BigDecimal.ZERO)))
        .withMessageContaining("uk_products_sku");
  }

  @Test
  void incrementsVersionOnUpdate() {
    Product product =
        products.saveAndFlush(new Product("VER-1", "Before", BigDecimal.TEN, BigDecimal.ZERO));
    long initialVersion = product.getVersion();

    product.setName("After");
    products.saveAndFlush(product);

    assertThat(product.getVersion()).isEqualTo(initialVersion + 1);
  }
}
