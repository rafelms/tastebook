package br.com.tastebook.integration.database;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.comum.SearchTerms;
import br.com.tastebook.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SearchEscapeIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void noCharacterBecomesAWildcardAfterEscapingAndNormalizing() {
        List<String> risky = jdbc.queryForList("""
                select chr(code) from generate_series(1, 1114111) as code
                where code not between 55296 and 57343
                  and public.normaliza(chr(code)) ~ '[%_\\\\]'
                """, String.class);

        assertThat(risky).isNotEmpty().allSatisfy(character -> {
            String escaped = SearchTerms.escapeLike(character);

            assertThat(matches("texto qualquer", escaped)).isFalse();
            assertThat(matches(character, escaped)).isTrue();
        });
    }

    @Test
    void charactersTheDatabaseRemovesDoNotCountInTheSearchTerm() {
        List<String> removed = jdbc.queryForList("""
                select chr(code) from generate_series(1, 1114111) as code
                where code not between 55296 and 57343
                  and btrim(public.normaliza(chr(code))) = ''
                """, String.class);

        assertThat(removed).isNotEmpty()
                .allSatisfy(character -> assertThat(SearchTerms.significantLength(character)).isZero());
    }

    private Boolean matches(String text, String escapedTerm) {
        return jdbc.queryForObject(
                "select public.normaliza(?) like '%' || public.normaliza(?) || '%' escape '\\'",
                Boolean.class, text, escapedTerm);
    }

}
