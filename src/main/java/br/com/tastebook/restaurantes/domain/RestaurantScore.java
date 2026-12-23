package br.com.tastebook.restaurantes.domain;

import java.math.BigDecimal;

public record RestaurantScore(Integer rating, long ratingCount) {

    public static final RestaurantScore NONE = new RestaurantScore(null, 0);

    public static RestaurantScore of(BigDecimal average, long ratingCount) {
        return new RestaurantScore(average.movePointRight(1).intValueExact(), ratingCount);
    }

}
