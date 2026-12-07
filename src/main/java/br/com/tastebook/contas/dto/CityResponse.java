package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.City;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Município brasileiro pela tabela do IBGE")
public record CityResponse(
        @Schema(description = "Código IBGE do município", example = "1721000")
        int id,

        @Schema(description = "Nome do município", example = "Palmas")
        String name,

        @Schema(description = "Sigla da UF", example = "TO")
        String state) {

    public static CityResponse from(City city) {
        return city == null ? null : new CityResponse(city.getId(), city.getName(), city.getState());
    }

}
