package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SearchTerms;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.CandidateCorrection;
import br.com.tastebook.restaurantes.domain.CandidateStatus;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import br.com.tastebook.restaurantes.dto.CandidateEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateRequest;
import br.com.tastebook.restaurantes.dto.CandidateResponse;
import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class AdminRestaurantCandidatesService {

    private static final Comparator<CandidateRequest> ORDER =
            Comparator.comparing((CandidateRequest item) -> item.source().name())
                    .thenComparing(CandidateRequest::sourceId);

    private final RestaurantCandidateRepository repository;
    private final CuisineRepository cuisineRepository;
    private final CityLookup cityLookup;
    private final RateLimiter rateLimiter;
    private final CandidateItemActions items;
    private final CandidateViews views;

    @Transactional
    ImportCandidatesResponse importBatch(UUID adminId, ImportCandidatesRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        List<CandidateRequest> sorted = request.items().stream().sorted(ORDER).toList();
        requireCities(sorted);
        requireCuisines(sorted);
        int created = 0;
        for (CandidateRequest item : sorted) {
            created += repository.insertIfAbsent(
                    item.source().name(),
                    item.sourceId(),
                    item.name(),
                    item.address(),
                    item.neighborhood(),
                    item.postalCode(),
                    item.cityId(),
                    item.cuisineId().shortValue(),
                    item.lat(),
                    item.lng(),
                    item.confidence());
        }
        int received = sorted.size();
        log.info("Candidatos importados: received={} created={} adminId={}", received, created, adminId);
        return new ImportCandidatesResponse(received, created, received - created);
    }

    PageResponse<CandidateResponse> list(
            UUID adminId, String query, CandidateStatus status, Integer cuisineId,
            boolean missingNeighborhood, boolean missingPostalCode, int page, int size) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_SEARCH, adminId);
        String term = Objects.requireNonNullElse(query, "");
        if (!term.isEmpty() && SearchTerms.significantLength(term) == 0) {
            throw new ApiException(ErrorType.BAD_REQUEST, "Digite pelo menos uma letra para buscar o candidato");
        }
        Page<RestaurantCandidate> found = repository.search(
                SearchTerms.escapeLike(term.strip()),
                status == null ? null : status.name(),
                cuisineId == null ? null : cuisineId.shortValue(),
                missingNeighborhood,
                missingPostalCode,
                PageRequest.of(page, size));
        Map<UUID, CandidateResponse> responses = views.toResponses(found.getContent()).stream()
                .collect(Collectors.toMap(CandidateResponse::id, Function.identity()));
        return PageResponse.from(found, candidate -> responses.get(candidate.getId()));
    }

    CandidateResponse edit(UUID adminId, UUID id, CandidateEditRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        items.correct(id, new CandidateCorrection(
                request.name(), request.address(), request.neighborhood(), request.postalCode(),
                request.cityId(), request.cuisineId() == null ? null : request.cuisineId().shortValue(),
                request.lat(), request.lng()));
        RestaurantCandidate saved = repository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Candidato não encontrado"));
        log.info("Candidato corrigido: candidateId={} adminId={}", id, adminId);
        return views.toResponses(List.of(saved)).get(0);
    }

    private void requireCities(List<CandidateRequest> items) {
        Set<Integer> ids = items.stream().map(CandidateRequest::cityId).collect(Collectors.toSet());
        Map<Integer, ?> found = cityLookup.findAll(ids);
        if (!found.keySet().containsAll(ids)) {
            throw new ApiException(ErrorType.BUSINESS_RULE, "Cidade não encontrada");
        }
    }

    private void requireCuisines(List<CandidateRequest> items) {
        Set<Short> ids = items.stream()
                .map(item -> item.cuisineId().shortValue())
                .collect(Collectors.toSet());
        Set<Short> found = cuisineRepository.findCuisines(ids).stream()
                .map(Cuisine::getId)
                .collect(Collectors.toSet());
        if (!found.containsAll(ids)) {
            throw new ApiException(ErrorType.BUSINESS_RULE, "Tipo de comida não encontrado");
        }
    }

}
