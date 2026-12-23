package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.localidades.CityInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Perfil público")
public record ProfileResponse(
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
        long followingCount) {

    public static ProfileResponse from(Profile profile, CityInfo city, FollowCounts counts) {
        return new ProfileResponse(
                profile.getUsername(),
                profile.getDisplayName(),
                ProfileCityResponse.from(city),
                profile.getAvatarColor(),
                counts.getFollowers(),
                counts.getFollowing());
    }

}
