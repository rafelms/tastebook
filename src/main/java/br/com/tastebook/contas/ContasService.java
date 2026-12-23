package br.com.tastebook.contas;

import br.com.tastebook.contas.domain.Profile;
import br.com.tastebook.contas.domain.ProfileInputs;
import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.MyProfileResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import br.com.tastebook.contas.dto.UsernameAvailabilityResponse;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.localidades.CityLookup;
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
    private final CityLookup cityLookup;

    MyProfileResponse getMine(UUID userId) {
        Profile profile = findOwn(userId);
        return toOwnResponse(profile, findCity(profile.getCityId()));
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
    MyProfileResponse create(UUID userId, CreateProfileRequest request) {
        rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId);
        ensureHasNoProfile(userId);
        ensureUsernameIsFree(request.username());
        CityInfo city = findCity(request.cityId());
        Profile profile = repository.save(Profile.create(
                userId,
                request.username(),
                request.displayName(),
                request.cityId(),
                Objects.requireNonNullElse(request.avatarColor(), DEFAULT_AVATAR_COLOR)));
        log.info("Perfil criado: profileId={}", userId);
        return toOwnResponse(profile, city);
    }

    @Transactional
    MyProfileResponse update(UUID userId, UpdateProfileRequest request) {
        rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId);
        Profile profile = findOwn(userId);
        CityInfo city = applyChanges(profile, request);
        log.info("Perfil atualizado: profileId={}", userId);
        return toOwnResponse(profile, city);
    }

    private CityInfo applyChanges(Profile profile, UpdateProfileRequest request) {
        if (request.displayName() != null) {
            profile.changeDisplayName(request.displayName());
        }
        CityInfo city = applyCity(profile, request);
        if (request.avatarColor() != null) {
            profile.changeAvatarColor(request.avatarColor());
        }
        return city;
    }

    private CityInfo applyCity(Profile profile, UpdateProfileRequest request) {
        if (request.removesCity()) {
            profile.changeCity(null);
            return null;
        }
        if (request.cityId() == null) {
            return findCity(profile.getCityId());
        }
        CityInfo city = cityLookup.require(request.cityId());
        profile.changeCity(city.id());
        return city;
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

    private CityInfo findCity(Integer cityId) {
        return cityId == null ? null : cityLookup.require(cityId);
    }

    private ProfileResponse toResponse(Profile profile) {
        return toResponse(profile, findCity(profile.getCityId()));
    }

    private MyProfileResponse toOwnResponse(Profile profile, CityInfo city) {
        return MyProfileResponse.from(toResponse(profile, city), repository.isAdmin(profile.getId()));
    }

    private ProfileResponse toResponse(Profile profile, CityInfo city) {
        return ProfileResponse.from(profile, city, repository.countFollows(profile.getId()));
    }

}
