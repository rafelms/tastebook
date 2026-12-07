package br.com.tastebook.contas;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import br.com.tastebook.contas.dto.UsernameAvailabilityResponse;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ContasService {

    private static final int DEFAULT_AVATAR_COLOR = 0;

    private final ContasRepository repository;
    private final RateLimiter rateLimiter;
    private final CitiesService citiesService;

    ProfileResponse getMine(UUID userId) {
        return toResponse(findOwn(userId));
    }

    ProfileResponse getByUsername(String rawUsername) {
        Profile profile = repository.findByUsername(ProfileInputs.normalizeUsername(rawUsername))
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Perfil não encontrado"));
        return toResponse(profile);
    }

    UsernameAvailabilityResponse checkAvailability(String rawUsername) {
        String username = ProfileInputs.normalizeUsername(rawUsername);
        if (!ProfileInputs.isValidUsername(username)) {
            throw new ApiException(ErrorType.BAD_REQUEST, "Formato de @usuário inválido");
        }
        return new UsernameAvailabilityResponse(!repository.existsByUsername(username));
    }

    @Transactional
    ProfileResponse create(UUID userId, CreateProfileRequest request) {
        rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId);
        ensureHasNoProfile(userId);
        ensureUsernameIsFree(request.username());
        Profile profile = repository.save(Profile.create(
                userId,
                request.username(),
                request.displayName(),
                request.cityId() == null ? null : citiesService.find(request.cityId()),
                Objects.requireNonNullElse(request.avatarColor(), DEFAULT_AVATAR_COLOR)));
        log.info("Perfil criado: profileId={}", userId);
        return toResponse(profile);
    }

    @Transactional
    ProfileResponse update(UUID userId, UpdateProfileRequest request) {
        rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId);
        Profile profile = findOwn(userId);
        applyChanges(profile, request);
        log.info("Perfil atualizado: profileId={}", userId);
        return toResponse(profile);
    }

    private void applyChanges(Profile profile, UpdateProfileRequest request) {
        if (request.displayName() != null) {
            profile.changeDisplayName(request.displayName());
        }
        if (request.removesCity()) {
            profile.changeCity(null);
        } else if (request.cityId() != null) {
            profile.changeCity(citiesService.find(request.cityId()));
        }
        if (request.avatarColor() != null) {
            profile.changeAvatarColor(request.avatarColor());
        }
    }

    private Profile findOwn(UUID userId) {
        return repository.findProfile(userId)
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Perfil ainda não cadastrado"));
    }

    private void ensureHasNoProfile(UUID userId) {
        if (repository.existsProfile(userId)) {
            throw new ApiException(ErrorType.CONFLICT, "Perfil já cadastrado");
        }
    }

    private void ensureUsernameIsFree(String username) {
        if (repository.existsByUsername(username)) {
            throw new ApiException(ErrorType.CONFLICT, "@usuário já está em uso");
        }
    }

    private ProfileResponse toResponse(Profile profile) {
        return ProfileResponse.from(profile, repository.countFollows(profile.getId()));
    }

}
