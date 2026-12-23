package br.com.tastebook.visitas.dto;

import br.com.tastebook.restaurantes.RestaurantInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Restaurante da visita")
public record VisitRestaurantResponse(
        @Schema(description = "Identificador")
        UUID id,

        @Schema(description = "Nome", example = "Sushi do Lago")
        String name,

        @Schema(description = "Bairro", example = "Plano Diretor Sul")
        String neighborhood) {

    public static VisitRestaurantResponse from(RestaurantInfo restaurant) {
        return new VisitRestaurantResponse(restaurant.id(), restaurant.name(), restaurant.neighborhood());
    }

}
