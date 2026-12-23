package br.com.tastebook.comum.internal;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.VisibleText;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class VisibleTextValidator implements ConstraintValidator<VisibleText, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isEmpty() || PlainText.hasVisibleCharacter(value);
    }

}
