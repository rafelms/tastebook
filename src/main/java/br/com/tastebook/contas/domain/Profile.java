package br.com.tastebook.contas.domain;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.localidades.CityInfo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Profile {

    public static final int DISPLAY_NAME_MAX = 60;
    public static final int AVATAR_COLOR_MAX = 7;

    @Id
    private UUID id;

    @NotNull
    @Pattern(regexp = ProfileInputs.USERNAME_PATTERN)
    @Column(nullable = false, length = 30, updatable = false)
    private String username;

    @NotBlank
    @VisibleText
    @SafeText
    @Size(max = DISPLAY_NAME_MAX)
    @Column(name = "display_name", nullable = false, length = DISPLAY_NAME_MAX)
    private String displayName;

    @Min(CityInfo.IBGE_CODE_MIN)
    @Max(CityInfo.IBGE_CODE_MAX)
    @Column(name = "city_id")
    private Integer cityId;

    @Min(0)
    @Max(AVATAR_COLOR_MAX)
    @Column(name = "avatar_color", nullable = false)
    private short avatarColor;

    public static Profile create(UUID id, String username, String displayName, Integer cityId, int avatarColor) {
        Profile profile = new Profile();
        profile.id = id;
        profile.username = username;
        profile.displayName = displayName;
        profile.cityId = cityId;
        profile.avatarColor = (short) avatarColor;
        return profile;
    }

    public void changeDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void changeCity(Integer cityId) {
        this.cityId = cityId;
    }

    public void changeAvatarColor(int avatarColor) {
        this.avatarColor = (short) avatarColor;
    }

}
