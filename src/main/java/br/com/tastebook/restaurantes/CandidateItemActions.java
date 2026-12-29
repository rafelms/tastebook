package br.com.tastebook.restaurantes;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.restaurantes.domain.CandidateCorrection;
import br.com.tastebook.restaurantes.domain.CandidateFailureReason;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import br.com.tastebook.restaurantes.domain.RestaurantDetails;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CandidateFailureResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
class CandidateItemActions {

    private final RestaurantCandidateRepository candidates;
    private final RestaurantRepository restaurants;
    private final CuisineRepository cuisines;
    private final CityLookup cityLookup;

    @Transactional
    void correct(UUID id, CandidateCorrection correction) {
        RestaurantCandidate candidate = lockPending(id);
        if (correction.cityId() != null) {
            cityLookup.require(correction.cityId());
        }
        if (correction.cuisineId() != null) {
            requireCuisine(correction.cuisineId());
        }
        candidate.correct(correction);
        candidates.saveAndFlush(candidate);
    }

    @Transactional
    Optional<CandidateFailureResponse> changeNeighborhoodAndCuisine(UUID id, String neighborhood, Short cuisineId) {
        Optional<RestaurantCandidate> locked = candidates.findForUpdate(id);
        if (locked.isEmpty()) {
            return failure(id, CandidateFailureReason.not_found);
        }
        RestaurantCandidate candidate = locked.get();
        if (!candidate.isPending()) {
            return failure(id, CandidateFailureReason.invalid_status);
        }
        if (neighborhood != null) {
            candidate.changeNeighborhood(neighborhood);
        }
        if (cuisineId != null) {
            candidate.changeCuisine(cuisineId);
        }
        candidates.saveAndFlush(candidate);
        return Optional.empty();
    }

    @Transactional
    Optional<CandidateFailureResponse> discard(UUID id) {
        Optional<RestaurantCandidate> locked = candidates.findForUpdate(id);
        if (locked.isEmpty()) {
            return failure(id, CandidateFailureReason.not_found);
        }
        RestaurantCandidate candidate = locked.get();
        if (!candidate.isPending()) {
            return failure(id, CandidateFailureReason.invalid_status);
        }
        candidate.discard();
        candidates.saveAndFlush(candidate);
        return Optional.empty();
    }

    @Transactional
    Optional<CandidateFailureResponse> restore(UUID id) {
        Optional<RestaurantCandidate> locked = candidates.findForUpdate(id);
        if (locked.isEmpty()) {
            return failure(id, CandidateFailureReason.not_found);
        }
        RestaurantCandidate candidate = locked.get();
        if (!candidate.isDiscarded()) {
            return failure(id, CandidateFailureReason.invalid_status);
        }
        candidate.restore();
        candidates.saveAndFlush(candidate);
        return Optional.empty();
    }

    @Transactional
    Optional<CandidateFailureResponse> approve(UUID id) {
        Optional<RestaurantCandidate> locked = candidates.findForUpdate(id);
        if (locked.isEmpty()) {
            return failure(id, CandidateFailureReason.not_found);
        }
        RestaurantCandidate candidate = locked.get();
        if (!candidate.isPending()) {
            return failure(id, CandidateFailureReason.invalid_status);
        }
        List<String> missing = missingFields(candidate);
        if (!missing.isEmpty()) {
            return Optional.of(new CandidateFailureResponse(id, CandidateFailureReason.missing_data, missing));
        }
        if (restaurants.existsSame(candidate.getName(), candidate.getAddress(), candidate.getCityId())) {
            return failure(id, CandidateFailureReason.duplicate);
        }
        Restaurant restaurant = restaurants.saveAndFlush(Restaurant.create(detailsOf(candidate)));
        candidate.approve(restaurant.getId());
        candidates.saveAndFlush(candidate);
        log.info("Restaurante criado por aprovação de candidato: candidateId={} restaurantId={}",
                id, restaurant.getId());
        return Optional.empty();
    }

    private RestaurantCandidate lockPending(UUID id) {
        RestaurantCandidate candidate = candidates.findForUpdate(id)
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Candidato não encontrado"));
        if (!candidate.isPending()) {
            throw new ApiException(ErrorType.CONFLICT, "Só candidato pendente pode ser corrigido");
        }
        return candidate;
    }

    private void requireCuisine(Short cuisineId) {
        if (cuisines.findCuisine(cuisineId).isEmpty()) {
            throw new ApiException(ErrorType.BUSINESS_RULE, "Tipo de comida não encontrado");
        }
    }

    private static List<String> missingFields(RestaurantCandidate candidate) {
        List<String> missing = new ArrayList<>();
        if (candidate.getAddress() == null) {
            missing.add("address");
        }
        if (candidate.getNeighborhood() == null) {
            missing.add("neighborhood");
        }
        if (candidate.getPostalCode() == null) {
            missing.add("postalCode");
        }
        return missing;
    }

    private static RestaurantDetails detailsOf(RestaurantCandidate candidate) {
        return new RestaurantDetails(
                candidate.getName(),
                candidate.getAddress(),
                candidate.getNeighborhood(),
                candidate.getPostalCode(),
                candidate.getCityId(),
                candidate.getCuisineId(),
                candidate.getLat(),
                candidate.getLng(),
                RestaurantStatus.active);
    }

    private static Optional<CandidateFailureResponse> failure(UUID id, CandidateFailureReason reason) {
        return Optional.of(CandidateFailureResponse.of(id, reason));
    }

}
