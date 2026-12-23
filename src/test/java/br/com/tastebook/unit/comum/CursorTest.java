package br.com.tastebook.unit.comum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.comum.Cursor;
import br.com.tastebook.exception.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CursorTest {

    private final Cursor cursor = new Cursor(Instant.parse("2026-12-23T10:00:00.123456Z"), UUID.randomUUID());

    @Test
    void decodesWhatItEncodedKeepingMicroseconds() {
        assertThat(Cursor.decode(cursor.encode("a"), "a")).isEqualTo(cursor);
        assertThat(cursor.encode("a")).hasSizeLessThanOrEqualTo(Cursor.TEXT_MAX);
    }

    @Test
    void absentTextIsTheStartOfTheList() {
        assertThat(Cursor.decode(null, "a")).isEqualTo(Cursor.decode("", "a"));
    }

    @Test
    void anyChangedCharacterAnotherScopeAndImpossibleDatesAreRefused() {
        String text = cursor.encode("a");
        for (int index = 0; index < text.length(); index++) {
            char other = text.charAt(index) == 'A' ? 'B' : 'A';
            assertRefused(text.substring(0, index) + other + text.substring(index + 1));
        }
        assertRefused(cursor.encode("b"));
        assertRefused(text + "=");
        assertRefused("' or 1=1 --");
        assertRefused(new Cursor(Instant.parse("+12000-01-01T00:00:00Z"), cursor.id()).encode("a"));
        assertRefused(new Cursor(Instant.parse("1969-01-01T00:00:00Z"), cursor.id()).encode("a"));
    }

    private void assertRefused(String text) {
        assertThatThrownBy(() -> Cursor.decode(text, "a")).isInstanceOf(ApiException.class);
    }

}
