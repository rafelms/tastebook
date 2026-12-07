package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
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
        @Size(max = Profile.DISPLAY_NAME_MAX)
        String displayName,

        @Schema(description = "Cidade (opcional)", example = "Palmas", maxLength = Profile.CITY_MAX)
        @Size(max = Profile.CITY_MAX)
        String city,

        @Schema(description = "Cor do avatar, de 0 a 7; padrão 0", example = "3", minimum = "0", maximum = "7")
        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public CreateProfileRequest {
        username = ProfileInputs.normalizeUsername(username);
        displayName = ProfileInputs.strip(displayName);
        city = ProfileInputs.stripToNull(city);
    }

}
