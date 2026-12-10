package com.dharmesh.invoice.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.common.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

  @Mock private CustomerRepository repository;

  private CustomerService service;

  @BeforeEach
  void setUp() {
    service = new CustomerService(repository, new CustomerMapperImpl());
  }

  @Test
  void searchWithNameUsesCaseInsensitiveContainsQuery() {
    Pageable pageable = PageRequest.of(0, 20);
    when(repository.findByNameContainingIgnoreCase("acme", pageable))
        .thenReturn(new PageImpl<>(List.of(CustomerFixtures.persisted(1)), pageable, 1));

    Page<CustomerResponse> page = service.search("  acme ", pageable);

    assertThat(page.getContent()).extracting(CustomerResponse::name).containsExactly("Acme B.V.");
    verify(repository, never()).findAll(any(Pageable.class));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "   ")
  void searchWithoutNameListsAll(String name) {
    Pageable pageable = PageRequest.of(0, 20);
    when(repository.findAll(pageable)).thenReturn(Page.empty(pageable));

    assertThat(service.search(name, pageable)).isEmpty();
  }

  @Test
  void getUnknownCustomerThrowsNotFound() {
    when(repository.findById(99L)).thenReturn(Optional.empty());

    assertThatExceptionOfType(ResourceNotFoundException.class)
        .isThrownBy(() -> service.get(99))
        .withMessage("Customer with id 99 was not found");
  }

  @Test
  void createMapsRequestToEntity() {
    when(repository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

    CustomerResponse created = service.create(CustomerFixtures.request());

    ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
    verify(repository).save(saved.capture());
    assertThat(saved.getValue().getCurrency().getCurrencyCode()).isEqualTo("EUR");
    assertThat(saved.getValue().getBillingAddress().countryCode()).isEqualTo("NL");
    assertThat(created.email()).isEqualTo("billing@acme.test");
  }

  @Test
  void updateOverwritesEditableFieldsAndFlushes() {
    Customer existing = CustomerFixtures.persisted(7);
    when(repository.findById(7L)).thenReturn(Optional.of(existing));
    CustomerRequest request =
        new CustomerRequest(
            "Acme Holding",
            "ap@acme.test",
            null,
            new AddressDto("Main St 1", null, "Berlin", "10115", null, "DE"),
            "USD");

    CustomerResponse updated = service.update(7, request);

    assertThat(updated.name()).isEqualTo("Acme Holding");
    assertThat(updated.taxId()).isNull();
    assertThat(updated.currency()).isEqualTo("USD");
    assertThat(existing.getBillingAddress().city()).isEqualTo("Berlin");
    verify(repository).flush();
  }

  @Test
  void deleteRemovesExistingCustomer() {
    Customer existing = CustomerFixtures.persisted(3);
    when(repository.findById(3L)).thenReturn(Optional.of(existing));

    service.delete(3);

    verify(repository).delete(existing);
  }

  @Test
  void deleteUnknownCustomerThrowsNotFound() {
    when(repository.findById(3L)).thenReturn(Optional.empty());

    assertThatExceptionOfType(ResourceNotFoundException.class).isThrownBy(() -> service.delete(3));
    verify(repository, never()).delete(any());
  }
}
