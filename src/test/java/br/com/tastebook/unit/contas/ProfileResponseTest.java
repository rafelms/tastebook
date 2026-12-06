package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.dto.ProfileResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProfileResponseTest {

    @Test
    void mapsPublicFieldsAndFollowCounts() {
        Profile profile = Profile.create(UUID.randomUUID(), "ana", "Ana Maria", "Palmas", 5);

        ProfileResponse response = ProfileResponse.from(profile, counts(12, 3));

        assertThat(response).isEqualTo(new ProfileResponse("ana", "Ana Maria", "Palmas", 5, 12, 3));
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
