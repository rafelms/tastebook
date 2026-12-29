package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantScore;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Página do restaurante")
public record RestaurantDetailResponse(
        @Schema(description = "Identificador do restaurante")
        UUID id,

        @Schema(description = "Nome", example = "Sushi do Lago")
        String name,

        @Schema(description = "Endereço", example = "Quadra 104 Sul, Rua SE 1, 10")
        String address,

        @Schema(description = "Bairro", example = "Plano Diretor Sul")
        String neighborhood,

        @Schema(description = "CEP com 8 dígitos; nulo em restaurantes antigos", example = "77001000")
        String postalCode,

        @Schema(description = "Cidade")
        RestaurantCityResponse city,

        @Schema(description = "Tipo de comida")
        CuisineResponse cuisine,

        @Schema(description = "Latitude", example = "-10.184")
        double lat,

        @Schema(description = "Longitude", example = "-48.333")
        double lng,

        @Schema(description = "Média em décimos, de 0 a 100 (95 = 9,5); nula sem avaliações", example = "95")
        Integer rating,

        @Schema(description = "Número de avaliações de pratos com nota", example = "12")
        long ratingCount) {

    public static RestaurantDetailResponse from(
            Restaurant restaurant, CityInfo city, Cuisine cuisine, RestaurantScore score) {
        return new RestaurantDetailResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getAddress(),
                restaurant.getNeighborhood(),
                restaurant.getPostalCode(),
                RestaurantCityResponse.from(city),
                CuisineResponse.from(cuisine),
                restaurant.getLat(),
                restaurant.getLng(),
                score.rating(),
                score.ratingCount());
    }

}
