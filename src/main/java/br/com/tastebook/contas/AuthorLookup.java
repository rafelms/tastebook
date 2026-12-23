package br.com.tastebook.contas;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuthorLookup {

    private final ContasRepository repository;

    @Transactional(readOnly = true)
    public Optional<AuthorInfo> find(UUID userId) {
        return repository.findProfile(userId)
                .map(profile -> new AuthorInfo(
                        profile.getId(), profile.getUsername(), profile.getDisplayName(), profile.getAvatarColor()));
    }

}
