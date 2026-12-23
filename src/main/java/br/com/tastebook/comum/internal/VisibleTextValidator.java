package br.com.tastebook.comum.internal;

import br.com.tastebook.comum.VisibleText;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Set;

public class VisibleTextValidator implements ConstraintValidator<VisibleText, String> {

    private static final Set<Integer> BLANK_GLYPHS = Set.of(0x115F, 0x1160, 0x2800, 0x3164, 0xFFA0);

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isEmpty() || value.codePoints().anyMatch(this::isVisible);
    }

    private boolean isVisible(int codePoint) {
        return !BLANK_GLYPHS.contains(codePoint) && switch (Character.getType(codePoint)) {
            case Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
                    Character.CONTROL, Character.FORMAT, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK,
                    Character.SURROGATE -> false;
            default -> true;
        };
    }

}
