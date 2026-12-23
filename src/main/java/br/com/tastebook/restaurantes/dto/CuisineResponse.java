package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.restaurantes.domain.Cuisine;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tipo de comida")
public record CuisineResponse(
        @Schema(description = "Identificador do tipo", example = "1")
        int id,

        @Schema(description = "Identificador em texto", example = "japonesa")
        String slug,

        @Schema(description = "Nome do tipo", example = "Japonesa")
        String name) {

    public static CuisineResponse from(Cuisine cuisine) {
        return new CuisineResponse(cuisine.getId(), cuisine.getSlug(), cuisine.getName());
    }

}
