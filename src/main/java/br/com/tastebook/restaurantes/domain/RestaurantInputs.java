package br.com.tastebook.restaurantes.domain;

import br.com.tastebook.comum.PlainText;

public final class RestaurantInputs {

    private RestaurantInputs() {
    }

    public static String strip(String raw) {
        return PlainText.strip(raw);
    }

}
