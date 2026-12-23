package br.com.tastebook.restaurantes.internal;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import java.util.Map;

public record RestaurantReferences(Map<Integer, CityInfo> cities, Map<Short, Cuisine> cuisines) {

    public CityInfo cityOf(Restaurant restaurant) {
        return cities.get(restaurant.getCityId());
    }

    public Cuisine cuisineOf(Restaurant restaurant) {
        return cuisines.get(restaurant.getCuisineId());
    }

}
