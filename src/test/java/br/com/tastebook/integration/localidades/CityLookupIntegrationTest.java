package br.com.tastebook.integration.localidades;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class CityLookupIntegrationTest {

    @Autowired
    private CityLookup cityLookup;

    @Test
    void existingCityIsReturned() {
        assertThat(cityLookup.require(1721000)).isEqualTo(new CityInfo(1721000, "Palmas", "TO"));
    }

    @Test
    void citiesAreReturnedInBatchByIbgeCode() {
        assertThat(cityLookup.findAll(List.of(1721000, 3550308, 9999999)))
                .containsOnlyKeys(1721000, 3550308)
                .containsEntry(1721000, new CityInfo(1721000, "Palmas", "TO"));
    }

    @Test
    void unknownCityIsRejectedAsBusinessRule() {
        assertThatThrownBy(() -> cityLookup.require(9999999))
                .isInstanceOf(ApiException.class)
                .hasMessage("Cidade não encontrada")
                .extracting(ex -> ((ApiException) ex).getType())
                .isEqualTo(ErrorType.BUSINESS_RULE);
    }

}
