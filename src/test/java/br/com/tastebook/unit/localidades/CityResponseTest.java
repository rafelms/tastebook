package br.com.tastebook.unit.localidades;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.localidades.domain.City;
import br.com.tastebook.localidades.dto.CityResponse;
import org.junit.jupiter.api.Test;

class CityResponseTest {

    @Test
    void mapsIbgeCodeNameAndState() {
        CityResponse response = CityResponse.from(City.of(1721000, "Palmas", "TO"));

        assertThat(response).isEqualTo(new CityResponse(1721000, "Palmas", "TO"));
    }

}
