package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.dto.ProfileCityResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.localidades.CityInfo;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProfileResponseTest {

    @Test
    void mapsPublicFieldsCityAndFollowCounts() {
        Profile profile = Profile.create(UUID.randomUUID(), "ana", "Ana Maria", 1721000, 5);

        ProfileResponse response = ProfileResponse.from(profile, new CityInfo(1721000, "Palmas", "TO"), counts(12, 3));

        assertThat(response).isEqualTo(new ProfileResponse(
                "ana", "Ana Maria", new ProfileCityResponse(1721000, "Palmas", "TO"), 5, 12, 3));
    }

    @Test
    void profileWithoutCityHasNoCity() {
        Profile profile = Profile.create(UUID.randomUUID(), "bia", "Bia", null, 0);

        assertThat(ProfileResponse.from(profile, null, counts(0, 0)).city()).isNull();
    }

    private FollowCounts counts(long followers, long following) {
        return new FollowCounts() {
            @Override
            public long getFollowers() {
                return followers;
            }

            @Override
            public long getFollowing() {
                return following;
            }
        };
    }

}
