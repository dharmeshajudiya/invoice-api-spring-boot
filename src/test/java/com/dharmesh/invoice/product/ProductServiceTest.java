package com.dharmesh.invoice.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.common.exception.DuplicateResourceException;
import com.dharmesh.invoice.common.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

  @Mock private ProductRepository repository;

  private ProductService service;

  @BeforeEach
  void setUp() {
    service = new ProductService(repository, new ProductMapperImpl());
  }

  @Test
  void createRejectsDuplicateSkuWithoutSaving() {
    when(repository.existsBySku("WID-1")).thenReturn(true);

    assertThatExceptionOfType(DuplicateResourceException.class)
        .isThrownBy(() ->
            service.create(
                new ProductCreateRequest("WID-1", "Widget", BigDecimal.TEN, new BigDecimal("21"))))
        .withMessageContaining("WID-1");
    verify(repository, never()).save(any());
  }

  @Test
  void createNormalizesScaleOfAmounts() {
    when(repository.existsBySku("WID-1")).thenReturn(false);
    when(repository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

    ProductResponse created =
        service.create(
            new ProductCreateRequest("WID-1", "Widget", new BigDecimal("5"), new BigDecimal("9")));

    assertThat(created.unitPrice()).isEqualTo(new BigDecimal("5.00"));
    assertThat(created.taxRate()).isEqualTo(new BigDecimal("9.00"));
  }

  @Test
  void updateChangesEditableFieldsButKeepsSku() {
    Product existing = new Product("WID-1", "Widget", BigDecimal.ONE, BigDecimal.ZERO);
    when(repository.findById(5L)).thenReturn(Optional.of(existing));

    ProductResponse updated =
        service.update(
            5,
            new ProductUpdateRequest("Widget Pro", new BigDecimal("12.50"), new BigDecimal("21")));

    assertThat(updated.sku()).isEqualTo("WID-1");
    assertThat(updated.name()).isEqualTo("Widget Pro");
    assertThat(updated.unitPrice()).isEqualTo(new BigDecimal("12.50"));
    verify(repository).flush();
  }

  @Test
  void updateUnknownProductThrowsNotFound() {
    when(repository.findById(5L)).thenReturn(Optional.empty());

    assertThatExceptionOfType(ResourceNotFoundException.class)
        .isThrownBy(() ->
            service.update(5, new ProductUpdateRequest("X", BigDecimal.ONE, BigDecimal.ZERO)));
  }
}
