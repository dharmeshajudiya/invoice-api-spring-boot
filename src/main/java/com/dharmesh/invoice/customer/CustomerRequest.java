package com.dharmesh.invoice.customer;

import com.dharmesh.invoice.common.validation.CurrencyCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Payload for creating or fully replacing a customer. */
public record CustomerRequest(
    @NotBlank @Size(max = 200) String name,
    @NotBlank @Email @Size(max = 320) String email,
    @Size(max = 50) String taxId,
    @NotNull @Valid AddressDto billingAddress,
    @NotBlank @CurrencyCode String currency) {}
