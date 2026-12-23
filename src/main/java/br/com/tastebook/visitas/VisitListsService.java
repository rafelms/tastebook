package br.com.tastebook.visitas;

import br.com.tastebook.comum.Cursor;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.contas.AuthorLookup;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.DishInfo;
import br.com.tastebook.restaurantes.RestaurantCatalog;
import br.com.tastebook.restaurantes.RestaurantInfo;
import br.com.tastebook.visitas.domain.DishRating;
import br.com.tastebook.visitas.domain.RatedDish;
import br.com.tastebook.visitas.domain.Visit;
import br.com.tastebook.visitas.dto.DishRatingResponse;
import br.com.tastebook.visitas.dto.VisitAuthorResponse;
import br.com.tastebook.visitas.dto.VisitDishResponse;
import br.com.tastebook.visitas.dto.VisitResponse;
import br.com.tastebook.visitas.dto.VisitRestaurantResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class VisitListsService {

    private final VisitRepository repository;
    private final DishRatingRepository ratingRepository;
    private final AuthorLookup authorLookup;
    private final RestaurantCatalog restaurantCatalog;
    private final RateLimiter rateLimiter;

    CursorPage<VisitResponse> restaurantVisits(UUID userId, UUID restaurantId, String cursor, int size) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_VISITS_LIST, userId);
        RestaurantInfo restaurant = restaurantCatalog.findActive(restaurantId).orElseThrow(
                () -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado"));
        String scope = "restaurant-visits:" + restaurantId;
        Cursor position = Cursor.decode(cursor, scope);
        List<Visit> visits = repository.findByRestaurantBefore(
                restaurantId, position.createdAt(), position.id(), Limit.of(size + 1));
        return CursorPage.from(
                visits,
                size,
                scope,
                visit -> new Cursor(visit.getCreatedAt(), visit.getId()),
                page -> toResponses(page, VisitRestaurantResponse.from(restaurant)));
    }

    CursorPage<DishRatingResponse> dishRatings(UUID userId, UUID dishId, String cursor, int size) {
        rateLimiter.acquire(RateLimitPolicy.DISH_RATINGS_LIST, userId);
        if (!restaurantCatalog.isDishVisible(dishId)) {
            throw new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Prato não encontrado");
        }
        String scope = "dish-ratings:" + dishId;
        Cursor position = Cursor.decode(cursor, scope);
        List<RatedDish> ratings = ratingRepository.findRatedBefore(
                dishId, position.createdAt(), position.id(), Limit.of(size + 1));
        return CursorPage.from(
                ratings,
                size,
                scope,
                rating -> new Cursor(rating.createdAt(), rating.id()),
                this::toRatingResponses);
    }

    private List<DishRatingResponse> toRatingResponses(List<RatedDish> ratings) {
        Map<UUID, AuthorInfo> authors = authorLookup.findAll(
                ratings.stream().map(RatedDish::authorId).collect(Collectors.toSet()));
        return ratings.stream()
                .filter(rating -> authors.containsKey(rating.authorId()))
                .map(rating -> DishRatingResponse.from(rating, authors.get(rating.authorId())))
                .toList();
    }

    private List<VisitResponse> toResponses(List<Visit> visits, VisitRestaurantResponse restaurant) {
        if (visits.isEmpty()) {
            return List.of();
        }
        List<DishRating> ratings = ratingRepository.findByVisits(visits.stream().map(Visit::getId).toList());
        Map<UUID, DishInfo> dishes = restaurantCatalog.findDishes(
                ratings.stream().map(DishRating::getDishId).collect(Collectors.toSet()));
        Map<UUID, List<VisitDishResponse>> dishesByVisit = ratings.stream()
                .filter(rating -> dishes.containsKey(rating.getDishId()))
                .collect(Collectors.groupingBy(
                        DishRating::getVisitId,
                        Collectors.mapping(rating -> toDish(rating, dishes.get(rating.getDishId())),
                                Collectors.toList())));
        Map<UUID, AuthorInfo> authors = authorLookup.findAll(
                visits.stream().map(Visit::getAuthorId).collect(Collectors.toSet()));
        return visits.stream()
                .filter(visit -> authors.containsKey(visit.getAuthorId()))
                .map(visit -> new VisitResponse(
                        visit.getId(),
                        VisitAuthorResponse.from(authors.get(visit.getAuthorId())),
                        restaurant,
                        visit.getStars(),
                        visit.getComment(),
                        dishesByVisit.getOrDefault(visit.getId(), List.of()),
                        visit.getCreatedAt()))
                .toList();
    }

    private VisitDishResponse toDish(DishRating rating, DishInfo dish) {
        Integer score = rating.getScore() == null ? null : rating.getScore().intValue();
        return new VisitDishResponse(dish.id(), dish.name(), score);
    }

}
