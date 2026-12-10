package com.dharmesh.invoice.customer;

import java.time.Instant;

public record CustomerResponse(
    Long id,
    String name,
    String email,
    String taxId,
    AddressDto billingAddress,
    String currency,
    long version,
    Instant createdAt,
    Instant updatedAt) {}
