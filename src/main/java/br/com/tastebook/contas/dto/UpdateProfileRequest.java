package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 1, max = Profile.DISPLAY_NAME_MAX)
        String displayName,

        @Size(max = Profile.CITY_MAX)
        String city,

        @Min(0)
        @Max(Profile.AVATAR_COLOR_MAX)
        Integer avatarColor) {

    public UpdateProfileRequest {
        displayName = ProfileInputs.strip(displayName);
        city = ProfileInputs.strip(city);
    }

}
