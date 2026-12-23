package br.com.tastebook.visitas;

import br.com.tastebook.comum.PlainText;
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
import br.com.tastebook.visitas.domain.Visit;
import br.com.tastebook.visitas.dto.CreateVisitRequest;
import br.com.tastebook.visitas.dto.VisitAuthorResponse;
import br.com.tastebook.visitas.dto.VisitDishRequest;
import br.com.tastebook.visitas.dto.VisitDishResponse;
import br.com.tastebook.visitas.dto.VisitResponse;
import br.com.tastebook.visitas.dto.VisitRestaurantResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class VisitsService {

    private static final String DEFAULT_COMMENT = "Visita registrada.";

    private final VisitRepository repository;
    private final DishRatingRepository ratingRepository;
    private final AuthorLookup authorLookup;
    private final RestaurantCatalog restaurantCatalog;
    private final RateLimiter rateLimiter;
    private final Validator validator;

    @Transactional
    VisitResponse publish(UUID userId, CreateVisitRequest request) {
        rateLimiter.acquire(RateLimitPolicy.VISIT_PUBLISH, userId);
        AuthorInfo author = authorLookup.find(userId).orElseThrow(() -> new ApiException(
                ErrorType.BUSINESS_RULE, "Complete seu perfil antes de publicar uma visita"));
        RestaurantInfo restaurant = restaurantCatalog.requireActive(request.restaurantId());
        List<DishInfo> dishes = restaurantCatalog.findOrCreateDishes(
                restaurant.id(), request.dishes().stream().map(VisitDishRequest::name).toList(), userId);
        Visit visit = repository.saveAndFlush(
                Visit.create(userId, restaurant.id(), request.stars(), commentOf(request)));
        List<VisitDishResponse> rated = rate(visit.getId(), dishes, request.dishes());
        log.info("Visita publicada: visitId={} authorId={} restaurantId={}",
                visit.getId(), userId, restaurant.id());
        return new VisitResponse(
                visit.getId(),
                VisitAuthorResponse.from(author),
                VisitRestaurantResponse.from(restaurant),
                visit.getStars(),
                visit.getComment(),
                rated,
                visit.getCreatedAt());
    }

    private String commentOf(CreateVisitRequest request) {
        String comment = request.comment();
        return comment == null || !PlainText.hasVisibleCharacter(comment) ? DEFAULT_COMMENT : comment;
    }

    private List<VisitDishResponse> rate(UUID visitId, List<DishInfo> dishes, List<VisitDishRequest> requested) {
        List<DishRating> ratings = IntStream.range(0, dishes.size())
                .mapToObj(position -> DishRating.create(
                        visitId, dishes.get(position).id(), requested.get(position).score(), position))
                .toList();
        ratings.forEach(this::validate);
        if (!ratings.isEmpty()) {
            ratingRepository.insertAll(
                    visitId,
                    ratings.stream().map(DishRating::getDishId).toArray(UUID[]::new),
                    ratings.stream().map(DishRating::getScore).toArray(Short[]::new));
        }
        return IntStream.range(0, dishes.size())
                .mapToObj(position -> new VisitDishResponse(
                        dishes.get(position).id(), dishes.get(position).name(), requested.get(position).score()))
                .toList();
    }

    private void validate(DishRating rating) {
        Set<ConstraintViolation<DishRating>> violations = validator.validate(rating);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

}
