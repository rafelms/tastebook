package br.com.tastebook.contas.dto;

import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;

public record ProfileResponse(
        String username,
        String displayName,
        String city,
        int avatarColor,
        long followersCount,
        long followingCount) {

    public static ProfileResponse from(Profile profile, FollowCounts counts) {
        return new ProfileResponse(
                profile.getUsername(),
                profile.getDisplayName(),
                profile.getCity(),
                profile.getAvatarColor(),
                counts.getFollowers(),
                counts.getFollowing());
    }

}
