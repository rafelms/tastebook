package br.com.tastebook.feed.dto;

import br.com.tastebook.restaurantes.RestaurantInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Restaurante da visita")
public record FeedRestaurantResponse(
        @Schema(description = "Identificador")
        UUID id,

        @Schema(description = "Nome", example = "Sushi do Lago")
        String name,

        @Schema(description = "Bairro", example = "Plano Diretor Sul")
        String neighborhood) {

    public static FeedRestaurantResponse from(RestaurantInfo restaurant) {
        return new FeedRestaurantResponse(restaurant.id(), restaurant.name(), restaurant.neighborhood());
    }

}
