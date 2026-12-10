package com.dharmesh.invoice.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The UTF-8 encoding of the value must not exceed {@link #value()} bytes. Used for passwords
 * because BCrypt only considers the first 72 bytes and rejects longer input. {@code null} is valid.
 */
@Documented
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxUtf8Bytes {

  int value();

  String message() default "must not exceed {value} bytes";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
