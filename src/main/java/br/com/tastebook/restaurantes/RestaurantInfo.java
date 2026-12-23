package br.com.tastebook.restaurantes;

import java.util.UUID;

public record RestaurantInfo(UUID id, String name, String neighborhood) {
}
