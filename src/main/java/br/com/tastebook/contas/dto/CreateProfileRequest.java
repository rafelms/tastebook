package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateProfileRequest(
        @NotBlank
        @Pattern(regexp = ProfileInputs.USERNAME_PATTERN,
                message = "deve ter de 3 a 30 caracteres entre letras minúsculas, números, _ e .")
        String username,

        @NotBlank
        @Size(max = Profile.DISPLAY_NAME_MAX)
        String displayName,

        @Size(max = Profile.CITY_MAX)
        String city,

        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public CreateProfileRequest {
        username = ProfileInputs.normalizeUsername(username);
        displayName = ProfileInputs.strip(displayName);
        city = ProfileInputs.stripToNull(city);
    }

}
