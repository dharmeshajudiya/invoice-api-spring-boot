package com.dharmesh.invoice.product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
    Long id,
    String sku,
    String name,
    BigDecimal unitPrice,
    BigDecimal taxRate,
    long version,
    Instant createdAt,
    Instant updatedAt) {}
