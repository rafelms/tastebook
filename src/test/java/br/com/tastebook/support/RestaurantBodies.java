package br.com.tastebook.support;

public final class RestaurantBodies {

    private RestaurantBodies() {
    }

    public static String restaurant(String name, String address) {
        return """
                {"name": "%s", "address": "%s", "neighborhood": "Plano Diretor Sul",
                 "postalCode": "77001000", "cityId": 1721000, "cuisineId": 1, "lat": -10.184, "lng": -48.333}
                """.formatted(name, address);
    }

}
