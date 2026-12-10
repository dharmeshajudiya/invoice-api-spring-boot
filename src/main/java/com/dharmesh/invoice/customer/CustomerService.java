package com.dharmesh.invoice.customer;

import com.dharmesh.invoice.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class CustomerService {

  private final CustomerRepository customers;
  private final CustomerMapper mapper;

  public CustomerService(CustomerRepository customers, CustomerMapper mapper) {
    this.customers = customers;
    this.mapper = mapper;
  }

  /** Lists customers, optionally filtered by a case-insensitive name fragment. */
  public Page<CustomerResponse> search(String name, Pageable pageable) {
    Page<Customer> page =
        StringUtils.hasText(name)
            ? customers.findByNameContainingIgnoreCase(name.strip(), pageable)
            : customers.findAll(pageable);
    return page.map(mapper::toResponse);
  }

  public CustomerResponse get(long id) {
    return mapper.toResponse(find(id));
  }

  @Transactional
  public CustomerResponse create(CustomerRequest request) {
    return mapper.toResponse(customers.save(mapper.toEntity(request)));
  }

  @Transactional
  public CustomerResponse update(long id, CustomerRequest request) {
    Customer customer = find(id);
    mapper.update(request, customer);
    // Flush so the response carries the incremented version and new updatedAt.
    customers.flush();
    return mapper.toResponse(customer);
  }

  @Transactional
  public void delete(long id) {
    customers.delete(find(id));
  }

  private Customer find(long id) {
    return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
  }
}
