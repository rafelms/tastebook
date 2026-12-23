package br.com.tastebook.contas.dto;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import br.com.tastebook.localidades.CityInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados do cadastro do perfil")
public record CreateProfileRequest(
        @Schema(description = "@usuário único; maiúsculas viram minúsculas", example = "ana.silva",
                pattern = ProfileInputs.USERNAME_PATTERN, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Pattern(regexp = ProfileInputs.USERNAME_PATTERN,
                message = "deve ter de 3 a 30 caracteres entre letras minúsculas, números, _ e .")
        String username,

        @Schema(description = "Nome exibido", example = "Ana Silva", maxLength = Profile.DISPLAY_NAME_MAX,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = Profile.DISPLAY_NAME_MAX)
        String displayName,

        @Schema(description = "Código IBGE da cidade (opcional), vindo de GET /api/cities", example = "1721000")
        @Min(CityInfo.IBGE_CODE_MIN)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Cor do avatar, de 0 a 7; padrão 0", example = "3", minimum = "0", maximum = "7")
        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public CreateProfileRequest {
        username = ProfileInputs.normalizeUsername(username);
        displayName = ProfileInputs.strip(displayName);
    }

}
