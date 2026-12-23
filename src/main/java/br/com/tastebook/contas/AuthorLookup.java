package br.com.tastebook.contas;

import br.com.tastebook.contas.domain.Profile;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuthorLookup {

    private final ContasRepository repository;

    @Transactional(readOnly = true)
    public Optional<AuthorInfo> find(UUID userId) {
        return repository.findProfile(userId).map(this::toInfo);
    }

    @Transactional(readOnly = true)
    public Map<UUID, AuthorInfo> findAll(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return repository.findProfiles(userIds).stream()
                .map(this::toInfo)
                .collect(Collectors.toMap(AuthorInfo::id, Function.identity()));
    }

    private AuthorInfo toInfo(Profile profile) {
        return new AuthorInfo(
                profile.getId(), profile.getUsername(), profile.getDisplayName(), profile.getAvatarColor());
    }

}
