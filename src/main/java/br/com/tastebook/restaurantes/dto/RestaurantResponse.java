package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Restaurante como a equipe o vê")
public record RestaurantResponse(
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

        @Schema(description = "Situação; hidden não aparece para o público", example = "active")
        RestaurantStatus status,

        @Schema(description = "Data do cadastro")
        Instant createdAt,

        @Schema(description = "Data da última alteração")
        Instant updatedAt) {

    public static RestaurantResponse from(Restaurant restaurant, CityInfo city, Cuisine cuisine) {
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getAddress(),
                restaurant.getNeighborhood(),
                restaurant.getPostalCode(),
                RestaurantCityResponse.from(city),
                CuisineResponse.from(cuisine),
                restaurant.getLat(),
                restaurant.getLng(),
                restaurant.getStatus(),
                restaurant.getCreatedAt(),
                restaurant.getUpdatedAt());
    }

}
