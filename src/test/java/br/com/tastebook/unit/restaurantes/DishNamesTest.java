package br.com.tastebook.unit.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.restaurantes.DishNames;
import java.util.List;
import org.junit.jupiter.api.Test;

class DishNamesTest {

    @Test
    void everyUnicodeSpaceBecomesOneCommonSpace() {
        for (int space : new int[] {0x00A0, 0x1680, 0x2000, 0x2009, 0x200A, 0x202F, 0x205F, 0x3000}) {
            String raw = Character.toString(space) + "Arroz " + Character.toString(space) + " Doce"
                    + Character.toString(space);

            assertThat(DishNames.clean(raw)).isEqualTo("Arroz Doce");
        }
    }

    @Test
    void invisibleCharactersAreRemoved() {
        for (int invisible : new int[] {0x00AD, 0x061C, 0x180E, 0x200B, 0x200C, 0x200D, 0x200E, 0x200F, 0x2060,
                0x2064, 0xFEFF, 0xFE00, 0xFE0E, 0xFE0F}) {
            String mark = Character.toString(invisible);

            assertThat(DishNames.clean(mark + "Te" + mark + "maki" + mark)).isEqualTo("Temaki");
        }
        assertThat(DishNames.clean("Prato 1\uFE0F")).isEqualTo("Prato 1");
        assertThat(DishNames.clean("Sushi \uD83C\uDF63\uFE0F\u200D")).isEqualTo("Sushi \uD83C\uDF63");
        assertThat(DishNames.clean("\u200B\u2060 \u00A0")).isEmpty();
    }

    @Test
    void emojisStayIntact() {
        List<String> emojis = List.of(
                "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67",
                "\uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08",
                "\uD83C\uDFF4\u200D\u2620\uFE0F",
                "\u2764\uFE0F",
                "\u2764\uFE0F\u200D\uD83D\uDD25",
                "1\uFE0F\u20E3",
                "#\uFE0F\u20E3",
                "\uD83D\uDC69\uD83C\uDFFD\u200D\uD83C\uDF73",
                "\uD83D\uDC08\u200D\u2B1B",
                "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC73\uDB40\uDC63\uDB40\uDC74\uDB40\uDC7F");

        assertThat(emojis).allSatisfy(emoji ->
                assertThat(DishNames.clean("Bolo " + emoji)).isEqualTo("Bolo " + emoji));
    }

    @Test
    void textWithForbiddenCharactersIsLeftForValidationToRefuse() {
        for (String raw : new String[] {"Temaki\t", "Te\u202Emaki", "Temaki\u2028", "Temaki\u206A",
                "Temaki\uD800", "Te\u200Bmaki\u0000"}) {
            assertThat(DishNames.clean(raw)).isEqualTo(raw);
        }
        assertThat(DishNames.clean(null)).isNull();
    }

}
