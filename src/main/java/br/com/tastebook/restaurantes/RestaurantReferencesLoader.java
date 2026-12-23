package br.com.tastebook.restaurantes;

import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.internal.RestaurantReferences;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RestaurantReferencesLoader {

    private final CityLookup cityLookup;
    private final CuisineRepository cuisineRepository;

    RestaurantReferences load(List<Restaurant> restaurants) {
        return new RestaurantReferences(
                cityLookup.findAll(
                        restaurants.stream().map(Restaurant::getCityId).collect(Collectors.toSet())),
                cuisineRepository
                        .findCuisines(restaurants.stream().map(Restaurant::getCuisineId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(Cuisine::getId, Function.identity())));
    }

}
