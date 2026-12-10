package com.dharmesh.invoice.customer;

import com.dharmesh.invoice.common.mapping.CentralMapperConfig;
import java.util.Currency;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(config = CentralMapperConfig.class)
public interface CustomerMapper {

  CustomerResponse toResponse(Customer customer);

  /** Overwrites every client-editable field of {@code customer} (PUT semantics). */
  void update(CustomerRequest request, @MappingTarget Customer customer);

  Address toAddress(AddressDto dto);

  /** Built explicitly so the entity's constructor invariants always apply. */
  default Customer toEntity(CustomerRequest request) {
    return new Customer(
        request.name(),
        request.email(),
        request.taxId(),
        toAddress(request.billingAddress()),
        Currency.getInstance(request.currency()));
  }
}
