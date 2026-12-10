package com.dharmesh.invoice.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class IsoCodeValidatorsTest {

  private final CountryCodeValidator countries = new CountryCodeValidator();
  private final CurrencyCodeValidator currencies = new CurrencyCodeValidator();

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"NL", "US", "IN", "DE"})
  void acceptsIsoCountryCodes(String code) {
    assertThat(countries.isValid(code, null)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"nl", "XX", "NLD", "", "N"})
  void rejectsInvalidCountryCodes(String code) {
    assertThat(countries.isValid(code, null)).isFalse();
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"EUR", "USD", "INR", "JPY"})
  void acceptsIsoCurrencyCodes(String code) {
    assertThat(currencies.isValid(code, null)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"eur", "ABC", "EURO", "", "E"})
  void rejectsInvalidCurrencyCodes(String code) {
    assertThat(currencies.isValid(code, null)).isFalse();
  }
}
