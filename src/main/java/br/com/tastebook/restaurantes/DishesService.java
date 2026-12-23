package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SearchTerms;
import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.contas.AuthorLookup;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.MenuDish;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.DishResponse;
import java.util.Map;
import java.util.Objects;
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
class DishesService {

    private final DishRepository repository;
    private final RestaurantRepository restaurantRepository;
    private final AuthorLookup authorLookup;
    private final RateLimiter rateLimiter;

    PageResponse<DishResponse> menu(UUID userId, UUID restaurantId, String query, int page, int size) {
        rateLimiter.acquire(RateLimitPolicy.DISH_LIST, userId);
        String term = validTerm(query);
        if (restaurantRepository.findByStatus(restaurantId, RestaurantStatus.active).isEmpty()) {
            throw new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado");
        }
        Page<MenuDish> dishes =
                repository.findMenu(restaurantId, SearchTerms.escapeLike(term), PageRequest.of(page, size));
        Map<UUID, AuthorInfo> authors = authorLookup.findAll(dishes.stream()
                .map(MenuDish::getAddedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        return PageResponse.from(dishes, dish -> DishResponse.from(
                dish, dish.getAddedBy() == null ? null : authors.get(dish.getAddedBy())));
    }

    private String validTerm(String query) {
        if (query == null || query.isEmpty()) {
            return "";
        }
        String term = DishNames.clean(query);
        if (SearchTerms.significantLength(term) == 0) {
            throw new ApiException(ErrorType.BAD_REQUEST, "Digite pelo menos uma letra para buscar o prato");
        }
        return term.strip();
    }

}
