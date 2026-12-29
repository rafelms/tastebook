package br.com.tastebook.restaurantes;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.dto.CandidateRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Transactional
    ImportCandidatesResponse importBatch(UUID adminId, ImportCandidatesRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        List<CandidateRequest> items = request.items().stream().sorted(ORDER).toList();
        requireCities(items);
        requireCuisines(items);
        int created = 0;
        for (CandidateRequest item : items) {
            created += repository.insertIfAbsent(
                    item.source().name(),
                    item.sourceId(),
                    item.name(),
                    item.address(),
                    item.neighborhood(),
                    item.cityId(),
                    item.cuisineId().shortValue(),
                    item.lat(),
                    item.lng(),
                    item.confidence());
        }
        int received = items.size();
        log.info("Candidatos importados: received={} created={} adminId={}", received, created, adminId);
        return new ImportCandidatesResponse(received, created, received - created);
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
