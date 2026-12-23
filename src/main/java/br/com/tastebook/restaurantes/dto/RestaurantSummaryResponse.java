package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantScore;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Restaurante na busca")
public record RestaurantSummaryResponse(
        @Schema(description = "Identificador do restaurante")
        UUID id,

        @Schema(description = "Nome", example = "Sushi do Lago")
        String name,

        @Schema(description = "Bairro", example = "Plano Diretor Sul")
        String neighborhood,

        @Schema(description = "Cidade")
        RestaurantCityResponse city,

        @Schema(description = "Tipo de comida")
        CuisineResponse cuisine,

        @Schema(description = "Média em décimos, de 0 a 100 (95 = 9,5); nula sem avaliações", example = "95")
        Integer rating,

        @Schema(description = "Número de avaliações de pratos com nota", example = "12")
        long ratingCount) {

    public static RestaurantSummaryResponse from(
            Restaurant restaurant, CityInfo city, Cuisine cuisine, RestaurantScore score) {
        return new RestaurantSummaryResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getNeighborhood(),
                RestaurantCityResponse.from(city),
                CuisineResponse.from(cuisine),
                score.rating(),
                score.ratingCount());
    }

}
