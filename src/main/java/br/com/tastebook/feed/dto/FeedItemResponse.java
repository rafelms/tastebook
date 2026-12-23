package br.com.tastebook.feed.dto;

import br.com.tastebook.visitas.VisitInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Visita no feed")
public record FeedItemResponse(
        @Schema(description = "Identificador da visita")
        UUID id,

        @Schema(description = "Autor")
        FeedAuthorResponse author,

        @Schema(description = "Restaurante")
        FeedRestaurantResponse restaurant,

        @Schema(description = "Nota geral em estrelas", example = "4")
        int stars,

        @Schema(description = "Comentário", example = "Visita registrada.")
        String comment,

        @Schema(description = "Pratos, na ordem enviada")
        List<FeedDishResponse> dishes,

        @Schema(description = "Data da publicação")
        Instant createdAt) {

    public static FeedItemResponse from(VisitInfo visit) {
        return new FeedItemResponse(
                visit.id(),
                FeedAuthorResponse.from(visit.author()),
                FeedRestaurantResponse.from(visit.restaurant()),
                visit.stars(),
                visit.comment(),
                visit.dishes().stream().map(FeedDishResponse::from).toList(),
                visit.createdAt());
    }

}
