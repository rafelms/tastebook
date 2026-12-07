package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.domain.City;
import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.dto.CityResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProfileResponseTest {

    @Test
    void mapsPublicFieldsCityAndFollowCounts() {
        Profile profile = Profile.create(
                UUID.randomUUID(), "ana", "Ana Maria", City.of(1721000, "Palmas", "TO"), 5);

        ProfileResponse response = ProfileResponse.from(profile, counts(12, 3));

        assertThat(response).isEqualTo(new ProfileResponse(
                "ana", "Ana Maria", new CityResponse(1721000, "Palmas", "TO"), 5, 12, 3));
    }

    @Test
    void profileWithoutCityHasNoCity() {
        Profile profile = Profile.create(UUID.randomUUID(), "bia", "Bia", null, 0);

        assertThat(ProfileResponse.from(profile, counts(0, 0)).city()).isNull();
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
