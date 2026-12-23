package br.com.tastebook.support;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class TestRestaurants {

    private TestRestaurants() {
    }

    public static UUID newRestaurant(JdbcTemplate jdbc, String name) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into restaurants (id, name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values (?, ?, ?, 'Centro', 1721000, -10, -48, 1)
                """, id, name, "Rua 1 " + id);
        return id;
    }

}
