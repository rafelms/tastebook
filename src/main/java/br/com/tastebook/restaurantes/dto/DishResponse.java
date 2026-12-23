package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.restaurantes.domain.MenuDish;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Prato do cardápio")
public record DishResponse(
        @Schema(description = "Identificador do prato")
        UUID id,

        @Schema(description = "Nome", example = "Temaki de salmão")
        String name,

        @Schema(description = "Média em décimos (95 = 9,5); nula sem nota", example = "95")
        Integer rating,

        @Schema(description = "Quantidade de notas", example = "12")
        long ratingCount,

        @Schema(description = "Quem avaliou primeiro; nulo se a conta não existe mais")
        DishAuthorResponse addedBy) {

    public static DishResponse from(MenuDish dish, AuthorInfo addedBy) {
        return new DishResponse(
                dish.getId(),
                dish.getName(),
                dish.getRating() == null ? null : dish.getRating().movePointRight(1).intValueExact(),
                dish.getRatingCount(),
                DishAuthorResponse.from(addedBy));
    }

}
