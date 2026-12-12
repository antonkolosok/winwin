package com.winwin.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NoNullCharacterValidator implements ConstraintValidator<NoNullCharacter, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.indexOf('\0') == -1;
    }
}
