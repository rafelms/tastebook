package br.com.tastebook.restaurantes.domain;

import java.math.BigDecimal;
import java.util.UUID;

public interface MenuDish {

    UUID getId();

    String getName();

    UUID getAddedBy();

    BigDecimal getRating();

    long getRatingCount();

}
