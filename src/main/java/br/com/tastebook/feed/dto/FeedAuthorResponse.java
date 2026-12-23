package br.com.tastebook.feed.dto;

import br.com.tastebook.contas.AuthorInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Quem publicou a visita")
public record FeedAuthorResponse(
        @Schema(description = "@usuário", example = "ana.silva")
        String username,

        @Schema(description = "Nome exibido", example = "Ana Silva")
        String displayName,

        @Schema(description = "Cor do avatar, de 0 a 7", example = "3")
        int avatarColor) {

    public static FeedAuthorResponse from(AuthorInfo author) {
        return new FeedAuthorResponse(author.username(), author.displayName(), author.avatarColor());
    }

}
