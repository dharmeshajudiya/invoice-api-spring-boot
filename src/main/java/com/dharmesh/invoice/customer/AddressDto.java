package com.dharmesh.invoice.customer;

import com.dharmesh.invoice.common.validation.CountryCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Postal address as exchanged over the API. */
public record AddressDto(
    @NotBlank @Size(max = 200) String line1,
    @Size(max = 200) String line2,
    @NotBlank @Size(max = 100) String city,
    @Size(max = 20) String postalCode,
    @Size(max = 100) String region,
    @NotBlank @CountryCode String countryCode) {}
