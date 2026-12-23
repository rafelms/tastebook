package br.com.tastebook.visitas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Visita publicada")
public record VisitResponse(
        @Schema(description = "Identificador da visita")
        UUID id,

        @Schema(description = "Autor")
        VisitAuthorResponse author,

        @Schema(description = "Restaurante")
        VisitRestaurantResponse restaurant,

        @Schema(description = "Nota geral em estrelas", example = "4")
        int stars,

        @Schema(description = "Comentário", example = "Visita registrada.")
        String comment,

        @Schema(description = "Pratos, na ordem enviada")
        List<VisitDishResponse> dishes,

        @Schema(description = "Data da publicação")
        Instant createdAt) {
}
