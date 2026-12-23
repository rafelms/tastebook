package br.com.tastebook.contas.dto;

import br.com.tastebook.localidades.CityInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "CityResponse", description = "Município brasileiro pela tabela do IBGE")
public record ProfileCityResponse(
        @Schema(description = "Código IBGE do município", example = "1721000")
        int id,

        @Schema(description = "Nome do município", example = "Palmas")
        String name,

        @Schema(description = "Sigla da UF", example = "TO")
        String state) {

    public static ProfileCityResponse from(CityInfo city) {
        return city == null ? null : new ProfileCityResponse(city.id(), city.name(), city.state());
    }

}
