package br.com.tastebook.restaurantes.domain;

import java.util.UUID;

public interface UpsertedDish {

    UUID getId();

    String getName();

    String getNameKey();

}
