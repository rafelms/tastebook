package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SearchTerms;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantScore;
import br.com.tastebook.restaurantes.domain.RestaurantStats;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.RestaurantDetailResponse;
import br.com.tastebook.restaurantes.dto.RestaurantSummaryResponse;
import br.com.tastebook.restaurantes.internal.RestaurantReferences;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class RestaurantsService {

    private static final int MIN_TERM_LENGTH = 2;

    private final RestaurantRepository repository;
    private final RestaurantReferencesLoader referencesLoader;
    private final RateLimiter rateLimiter;

    PageResponse<RestaurantSummaryResponse> search(UUID userId, String query, int page, int size) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_PUBLIC_SEARCH, userId);
        String term = validTerm(query);
        Page<Restaurant> restaurants =
                repository.searchActive(SearchTerms.escapeLike(term), PageRequest.of(page, size));
        RestaurantReferences references = referencesLoader.load(restaurants.getContent());
        Map<UUID, RestaurantScore> scores = scoresOf(restaurants.getContent());
        return PageResponse.from(restaurants, restaurant -> RestaurantSummaryResponse.from(
                restaurant,
                references.cityOf(restaurant),
                references.cuisineOf(restaurant),
                scores.getOrDefault(restaurant.getId(), RestaurantScore.NONE)));
    }

    RestaurantDetailResponse get(UUID userId, UUID restaurantId) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_VIEW, userId);
        Restaurant restaurant = repository.findByStatus(restaurantId, RestaurantStatus.active)
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado"));
        RestaurantReferences references = referencesLoader.load(List.of(restaurant));
        return RestaurantDetailResponse.from(
                restaurant,
                references.cityOf(restaurant),
                references.cuisineOf(restaurant),
                scoresOf(List.of(restaurant)).getOrDefault(restaurant.getId(), RestaurantScore.NONE));
    }

    private String validTerm(String query) {
        String term = query.strip();
        if (SearchTerms.significantLength(term) < MIN_TERM_LENGTH) {
            throw new ApiException(ErrorType.BAD_REQUEST, "Digite pelo menos 2 letras para buscar o restaurante");
        }
        return term;
    }

    private Map<UUID, RestaurantScore> scoresOf(List<Restaurant> restaurants) {
        if (restaurants.isEmpty()) {
            return Map.of();
        }
        return repository.findStats(restaurants.stream().map(Restaurant::getId).toList()).stream()
                .collect(Collectors.toMap(
                        RestaurantStats::getRestaurantId,
                        stats -> RestaurantScore.of(stats.getRating(), stats.getRatingCount())));
    }

}
