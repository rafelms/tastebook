package br.com.tastebook.restaurantes.domain;

import java.math.BigDecimal;
import java.util.UUID;

public interface RestaurantStats {

    UUID getRestaurantId();

    long getRatingCount();

    BigDecimal getRating();

}
