package br.com.tastebook.contas.dto;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import br.com.tastebook.localidades.CityInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Schema(description = "Campos do perfil a alterar; os ausentes ficam como estão")
public record UpdateProfileRequest(
        @Schema(description = "Novo nome exibido", example = "Ana Maria Silva", minLength = 1,
                maxLength = Profile.DISPLAY_NAME_MAX)
        @Size(min = 1, max = Profile.DISPLAY_NAME_MAX)
        @VisibleText
        @SafeText
        String displayName,

        @Schema(description = "Código IBGE da nova cidade; 0 remove a cidade", example = "1721000")
        @Min(REMOVE_CITY)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Nova cor do avatar, de 0 a 7", example = "5", minimum = "0", maximum = "7")
        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public static final int REMOVE_CITY = 0;

    public UpdateProfileRequest {
        displayName = ProfileInputs.strip(displayName);
    }

    public boolean removesCity() {
        return cityId != null && cityId == REMOVE_CITY;
    }

}
