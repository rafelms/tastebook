package br.com.tastebook.contas.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Perfil de quem está logado")
public record MyProfileResponse(
        @Schema(description = "@usuário", example = "ana.silva")
        String username,

        @Schema(description = "Nome exibido", example = "Ana Silva")
        String displayName,

        @Schema(description = "Cidade; ausente quando não informada")
        ProfileCityResponse city,

        @Schema(description = "Cor do avatar, de 0 a 7", example = "3")
        int avatarColor,

        @Schema(description = "Quantidade de seguidores", example = "12")
        long followersCount,

        @Schema(description = "Quantidade de perfis que segue", example = "8")
        long followingCount,

        @Schema(description = "true se a pessoa é da equipe", example = "false")
        boolean admin) {

    public static MyProfileResponse from(ProfileResponse profile, boolean admin) {
        return new MyProfileResponse(
                profile.username(),
                profile.displayName(),
                profile.city(),
                profile.avatarColor(),
                profile.followersCount(),
                profile.followingCount(),
                admin);
    }

}
