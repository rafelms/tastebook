package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.localidades.CityInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "CityResponse", description = "Município brasileiro pela tabela do IBGE")
public record RestaurantCityResponse(
        @Schema(description = "Código IBGE do município", example = "1721000")
        int id,

        @Schema(description = "Nome do município", example = "Palmas")
        String name,

        @Schema(description = "Sigla da UF", example = "TO")
        String state) {

    public static RestaurantCityResponse from(CityInfo city) {
        return new RestaurantCityResponse(city.id(), city.name(), city.state());
    }

}
