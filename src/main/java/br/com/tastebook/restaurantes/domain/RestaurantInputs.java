package br.com.tastebook.restaurantes.domain;

public final class RestaurantInputs {

    private RestaurantInputs() {
    }

    public static String strip(String raw) {
        return raw == null ? null : raw.strip();
    }

}
