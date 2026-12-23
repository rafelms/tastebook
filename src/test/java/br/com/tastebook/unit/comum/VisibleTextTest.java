package br.com.tastebook.unit.comum;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.comum.VisibleText;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class VisibleTextTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void textMadeOnlyOfInvisibleCharactersIsRejected() {
        assertThat(isValid("\u00A0")).isFalse();
        assertThat(isValid("\u200B\u200C\u200D\u2060\uFEFF")).isFalse();
        assertThat(isValid("\u3164\u115F\u2800")).isFalse();
        assertThat(isValid("\u00AD\u034F\uFE0F\u0000")).isFalse();
    }

    @Test
    void textWithAnyVisibleCharacterIsAccepted() {
        assertThat(isValid("Açaí")).isTrue();
        assertThat(isValid("\uD83C\uDF63")).isTrue();
        assertThat(isValid("\u2764\uFE0F")).isTrue();
        assertThat(isValid("Bar\u00A0do\u200B Zé")).isTrue();
        assertThat(isValid(null)).isTrue();
    }

    private boolean isValid(String value) {
        return validator.validate(new Named(value)).isEmpty();
    }

    private record Named(@VisibleText String value) {
    }

}
