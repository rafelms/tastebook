package br.com.tastebook.unit.comum;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.comum.SearchTerms;
import org.junit.jupiter.api.Test;

class SearchTermsTest {

    @Test
    void likeWildcardsAndEscapeCharacterAreEscaped() {
        assertThat(SearchTerms.escapeLike("100%_a\\b")).isEqualTo("100\\%\\_a\\\\b");
    }

    @Test
    void lookalikesThatTheDatabaseTurnsIntoWildcardsAreEscaped() {
        assertThat(SearchTerms.escapeLike("\uFF05\uFE6A\uFF3F")).isEqualTo("\\%\\%\\_");
        assertThat(SearchTerms.escapeLike("\uFF3C\uFE68\u2216")).isEqualTo("\\\\\\\\\\\\");
    }

    @Test
    void marksThatNormalizationRemovesDoNotCount() {
        assertThat(SearchTerms.significantLength("\u0301\u0301")).isZero();
        assertThat(SearchTerms.significantLength("\u0301 \u20DD")).isZero();
        assertThat(SearchTerms.significantLength("e\u0301")).isEqualTo(1);
        assertThat(SearchTerms.significantLength("  pé ")).isEqualTo(2);
    }

    @Test
    void plainTextIsKept() {
        assertThat(SearchTerms.escapeLike("São Paulo")).isEqualTo("São Paulo");
    }

}
