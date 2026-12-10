package com.dharmesh.invoice.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The value must be a known upper-case ISO 4217 currency code. {@code null} is valid. */
@Documented
@Constraint(validatedBy = CurrencyCodeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrencyCode {

  String message() default "must be an ISO 4217 currency code, e.g. EUR";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
