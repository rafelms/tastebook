package br.com.tastebook.restaurantes;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.restaurantes.domain.Dish;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.domain.UpsertedDish;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RestaurantCatalog {

    private final RestaurantRepository restaurantRepository;
    private final DishRepository dishRepository;

    @Transactional(readOnly = true)
    public RestaurantInfo requireActive(UUID restaurantId) {
        return findActive(restaurantId)
                .orElseThrow(() -> new ApiException(ErrorType.BUSINESS_RULE, "Restaurante não encontrado"));
    }

    @Transactional(readOnly = true)
    public Optional<RestaurantInfo> findActive(UUID restaurantId) {
        return restaurantRepository.findByStatus(restaurantId, RestaurantStatus.active)
                .map(restaurant -> new RestaurantInfo(
                        restaurant.getId(), restaurant.getName(), restaurant.getNeighborhood()));
    }

    @Transactional(readOnly = true)
    public Map<UUID, RestaurantInfo> findAllActive(Collection<UUID> restaurantIds) {
        if (restaurantIds.isEmpty()) {
            return Map.of();
        }
        return restaurantRepository.findAllByStatus(restaurantIds, RestaurantStatus.active).stream()
                .map(restaurant -> new RestaurantInfo(
                        restaurant.getId(), restaurant.getName(), restaurant.getNeighborhood()))
                .collect(Collectors.toMap(RestaurantInfo::id, Function.identity()));
    }

    @Transactional(readOnly = true)
    public boolean isDishVisible(UUID dishId) {
        return dishRepository.isInActiveRestaurant(dishId);
    }

    @Transactional(readOnly = true)
    public Map<UUID, DishInfo> findDishes(Collection<UUID> dishIds) {
        if (dishIds.isEmpty()) {
            return Map.of();
        }
        return dishRepository.findDishes(dishIds).stream()
                .collect(Collectors.toMap(Dish::getId, dish -> new DishInfo(dish.getId(), dish.getName())));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<DishInfo> findOrCreateDishes(UUID restaurantId, List<String> names, UUID addedBy) {
        if (names.isEmpty()) {
            return List.of();
        }
        String[] requested = names.toArray(String[]::new);
        List<String> keys = dishRepository.nameKeys(requested);
        ensureNoRepetition(keys);
        Map<String, UpsertedDish> dishes = dishRepository.findOrCreate(restaurantId, requested, addedBy).stream()
                .collect(Collectors.toMap(UpsertedDish::getNameKey, Function.identity()));
        return keys.stream()
                .map(dishes::get)
                .map(dish -> new DishInfo(dish.getId(), dish.getName()))
                .toList();
    }

    private void ensureNoRepetition(List<String> keys) {
        if (new HashSet<>(keys).size() != keys.size()) {
            throw new ApiException(ErrorType.BUSINESS_RULE, "O mesmo prato aparece mais de uma vez na visita");
        }
    }

}
