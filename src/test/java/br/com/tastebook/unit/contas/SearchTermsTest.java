package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.domain.SearchTerms;
import org.junit.jupiter.api.Test;

class SearchTermsTest {

    @Test
    void likeWildcardsAndEscapeCharacterAreEscaped() {
        assertThat(SearchTerms.escapeLike("100%_a\\b")).isEqualTo("100\\%\\_a\\\\b");
    }

    @Test
    void plainTextIsKept() {
        assertThat(SearchTerms.escapeLike("São Paulo")).isEqualTo("São Paulo");
    }

}
