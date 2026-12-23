package br.com.tastebook.unit.comum;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.comum.PlainText;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PlainTextTest {

    @Test
    void stripKeepsTextWithForbiddenCharactersSoValidationCanRejectIt() {
        assertThat(PlainText.strip("  Sushi ")).isEqualTo("Sushi");
        assertThat(PlainText.strip("\tSushi")).isEqualTo("\tSushi");
        assertThat(PlainText.strip(" Sushi\n")).isEqualTo(" Sushi\n");
        assertThat(PlainText.strip("Sushi\u0000")).isEqualTo("Sushi\u0000");
        assertThat(PlainText.strip(null)).isNull();
    }

    @Test
    void multilineStripTurnsCrlfIntoLfAndTrimsLineBreaks() {
        assertThat(PlainText.stripMultiline(" um\r\ndois\r\n")).isEqualTo("um\ndois");
        assertThat(PlainText.stripMultiline("um\rdois ")).isEqualTo("um\rdois ");
    }

    @Test
    void controlsAndBidirectionalOverridesAreForbiddenButJoinersAndMarksAreNot() {
        assertThat(IntStream.of(0x00, 0x09, 0x0A, 0x0D, 0x7F, 0x85, 0x202A, 0x202E, 0x2066, 0x2069,
                0x2028, 0x2029, 0x206A, 0x206F, 0xD800, 0xDFFF).boxed())
                .allMatch(codePoint -> PlainText.isForbidden(codePoint, false));
        assertThat(IntStream.of(0x200D, 0x200E, 0x200F, 0x061C, 0x1F468, 0x20, 'a').boxed())
                .noneMatch(codePoint -> PlainText.isForbidden(codePoint, false));
        assertThat(PlainText.isForbidden('\n', true)).isFalse();
        assertThat(PlainText.isForbidden('\r', true)).isTrue();
        assertThat(PlainText.isForbidden('\t', true)).isTrue();
    }

}
