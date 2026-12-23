package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.contas.AuthorInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Quem avaliou o prato primeiro")
public record DishAuthorResponse(
        @Schema(description = "@usuário", example = "ana.silva")
        String username,

        @Schema(description = "Nome exibido", example = "Ana Silva")
        String displayName,

        @Schema(description = "Cor do avatar, de 0 a 7", example = "3")
        int avatarColor) {

    public static DishAuthorResponse from(AuthorInfo author) {
        return author == null
                ? null
                : new DishAuthorResponse(author.username(), author.displayName(), author.avatarColor());
    }

}
