package br.com.tastebook.restaurantes.domain;

public record RestaurantDetails(
        String name,
        String address,
        String neighborhood,
        Integer cityId,
        Short cuisineId,
        Double lat,
        Double lng,
        RestaurantStatus status) {
}
