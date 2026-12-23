package br.com.tastebook.visitas.dto;

import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.visitas.domain.RatedDish;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Avaliação de um prato")
public record DishRatingResponse(
        @Schema(description = "Identificador da avaliação")
        UUID id,

        @Schema(description = "Visita em que a nota foi dada")
        UUID visitId,

        @Schema(description = "Autor")
        VisitAuthorResponse author,

        @Schema(description = "Nota em décimos (95 = 9,5)", example = "95")
        int score,

        @Schema(description = "Comentário da visita", example = "Visita registrada.")
        String comment,

        @Schema(description = "Data da avaliação")
        Instant createdAt) {

    public static DishRatingResponse from(RatedDish rating, AuthorInfo author) {
        return new DishRatingResponse(
                rating.id(),
                rating.visitId(),
                VisitAuthorResponse.from(author),
                rating.score(),
                rating.comment(),
                rating.createdAt());
    }

}
