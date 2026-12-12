package com.winwin.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import static java.nio.charset.StandardCharsets.UTF_8;

public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {
    private int max;

    @Override
    public void initialize(MaxUtf8Bytes constraint) {
        max = constraint.value();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || (value.length() <= max && value.getBytes(UTF_8).length <= max);
    }
}
