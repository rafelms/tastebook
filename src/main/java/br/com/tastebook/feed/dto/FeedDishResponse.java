package br.com.tastebook.feed.dto;

import br.com.tastebook.visitas.VisitDishInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Prato avaliado")
public record FeedDishResponse(
        @Schema(description = "Identificador do prato")
        UUID id,

        @Schema(description = "Nome do prato no cardápio", example = "Temaki de salmão")
        String name,

        @Schema(description = "Nota em décimos; nula sem nota", example = "95")
        Integer score) {

    public static FeedDishResponse from(VisitDishInfo dish) {
        return new FeedDishResponse(dish.id(), dish.name(), dish.score());
    }

}
