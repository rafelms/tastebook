package br.com.tastebook.comum.internal;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.SafeText;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SafeTextValidator implements ConstraintValidator<SafeText, String> {

    private boolean multiline;

    @Override
    public void initialize(SafeText constraint) {
        multiline = constraint.multiline();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null
                || value.codePoints().noneMatch(codePoint -> PlainText.isForbidden(codePoint, multiline));
    }

}
