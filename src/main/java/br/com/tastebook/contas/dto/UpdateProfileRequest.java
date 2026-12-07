package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Schema(description = "Campos do perfil a alterar; os ausentes ficam como estão")
public record UpdateProfileRequest(
        @Schema(description = "Novo nome exibido", example = "Ana Maria Silva", minLength = 1,
                maxLength = Profile.DISPLAY_NAME_MAX)
        @Size(min = 1, max = Profile.DISPLAY_NAME_MAX)
        String displayName,

        @Schema(description = "Nova cidade; texto vazio remove a cidade", example = "Palmas",
                maxLength = Profile.CITY_MAX)
        @Size(max = Profile.CITY_MAX)
        String city,

        @Schema(description = "Nova cor do avatar, de 0 a 7", example = "5", minimum = "0", maximum = "7")
        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public UpdateProfileRequest {
        displayName = ProfileInputs.strip(displayName);
        city = ProfileInputs.strip(city);
    }

}
