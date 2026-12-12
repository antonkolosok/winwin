package com.winwin.auth.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Documented
@Target(FIELD)
@Retention(RUNTIME)
@Constraint(validatedBy = NoNullCharacterValidator.class)
public @interface NoNullCharacter {
    String message() default "must not contain a null character";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
