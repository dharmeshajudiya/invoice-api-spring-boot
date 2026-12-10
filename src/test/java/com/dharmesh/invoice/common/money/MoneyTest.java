package com.dharmesh.invoice.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "10, 10.00",
    "10.005, 10.00", // half-even: rounds to the even neighbour
    "10.015, 10.02",
    "10.0151, 10.02",
    "-2.345, -2.34"
  })
  void normalizesToTwoDecimalsWithBankersRounding(String input, String expected) {
    BigDecimal result = Money.normalize(new BigDecimal(input));

    assertThat(result).isEqualTo(new BigDecimal(expected));
    assertThat(result.scale()).isEqualTo(Money.SCALE);
  }

  @Test
  void rejectsNull() {
    assertThatNullPointerException().isThrownBy(() -> Money.normalize(null));
  }
}
