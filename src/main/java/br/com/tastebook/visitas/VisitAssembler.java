package br.com.tastebook.visitas;

import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.contas.AuthorLookup;
import br.com.tastebook.restaurantes.DishInfo;
import br.com.tastebook.restaurantes.RestaurantCatalog;
import br.com.tastebook.restaurantes.RestaurantInfo;
import br.com.tastebook.visitas.domain.DishRating;
import br.com.tastebook.visitas.domain.Visit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class VisitAssembler {

    private final DishRatingRepository ratingRepository;
    private final AuthorLookup authorLookup;
    private final RestaurantCatalog restaurantCatalog;

    List<VisitInfo> assemble(List<Visit> visits, Map<UUID, RestaurantInfo> restaurants) {
        if (visits.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<VisitDishInfo>> dishesByVisit = dishesOf(visits);
        Map<UUID, AuthorInfo> authors = authorLookup.findAll(
                visits.stream().map(Visit::getAuthorId).collect(Collectors.toSet()));
        return visits.stream()
                .filter(visit -> authors.containsKey(visit.getAuthorId())
                        && restaurants.containsKey(visit.getRestaurantId()))
                .map(visit -> new VisitInfo(
                        visit.getId(),
                        authors.get(visit.getAuthorId()),
                        restaurants.get(visit.getRestaurantId()),
                        visit.getStars(),
                        visit.getComment(),
                        dishesByVisit.getOrDefault(visit.getId(), List.of()),
                        visit.getCreatedAt()))
                .toList();
    }

    private Map<UUID, List<VisitDishInfo>> dishesOf(List<Visit> visits) {
        List<DishRating> ratings = ratingRepository.findByVisits(visits.stream().map(Visit::getId).toList());
        Map<UUID, DishInfo> dishes = restaurantCatalog.findDishes(
                ratings.stream().map(DishRating::getDishId).collect(Collectors.toSet()));
        return ratings.stream()
                .filter(rating -> dishes.containsKey(rating.getDishId()))
                .collect(Collectors.groupingBy(
                        DishRating::getVisitId,
                        Collectors.mapping(rating -> toDish(rating, dishes.get(rating.getDishId())),
                                Collectors.toList())));
    }

    private VisitDishInfo toDish(DishRating rating, DishInfo dish) {
        Integer score = rating.getScore() == null ? null : rating.getScore().intValue();
        return new VisitDishInfo(dish.id(), dish.name(), score);
    }

}
