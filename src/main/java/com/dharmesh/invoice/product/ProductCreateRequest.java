package com.dharmesh.invoice.product;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Payload for creating a product. Amounts with more than two decimals are rejected rather than
 * silently rounded.
 */
public record ProductCreateRequest(
    @NotBlank
        @Size(max = 64)
        @Pattern(
            regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*$",
            message = "may contain only letters, digits, '.', '_' and '-'")
        String sku,
    @NotBlank @Size(max = 200) String name,
    @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal unitPrice,
    @NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2)
        BigDecimal taxRate) {}
