package com.dharmesh.invoice.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Monetary arithmetic conventions shared across the application: amounts are {@link BigDecimal}
 * with {@value #SCALE} decimal places, rounded with banker's rounding ({@link
 * RoundingMode#HALF_EVEN}) to avoid systematic bias when summing many rounded values.
 */
public final class Money {

  public static final int SCALE = 2;
  public static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;

  private Money() {}

  /** Returns {@code amount} at the standard monetary scale. */
  public static BigDecimal normalize(BigDecimal amount) {
    return Objects.requireNonNull(amount, "amount must not be null").setScale(SCALE, ROUNDING);
  }
}
