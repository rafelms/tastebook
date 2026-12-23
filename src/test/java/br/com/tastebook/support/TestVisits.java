package br.com.tastebook.support;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class TestVisits {

    private TestVisits() {
    }

    public static UUID newDish(JdbcTemplate jdbc, UUID restaurantId, String name, UUID addedBy) {
        return jdbc.queryForObject(
                "insert into dishes (restaurant_id, name, added_by) values (?, ?, ?) returning id",
                UUID.class, restaurantId, name, addedBy);
    }

    public static UUID newVisit(JdbcTemplate jdbc, UUID authorId, UUID restaurantId, Instant createdAt) {
        return jdbc.queryForObject("""
                insert into visits (author_id, restaurant_id, stars, comment, created_at)
                values (?, ?, 4, 'Visita registrada.', ?) returning id
                """, UUID.class, authorId, restaurantId, createdAt.atOffset(ZoneOffset.UTC));
    }

    public static UUID rate(JdbcTemplate jdbc, UUID visitId, UUID dishId, Integer score, int position) {
        return jdbc.queryForObject("""
                insert into dish_ratings (visit_id, dish_id, score, position, created_at)
                select id, ?, ?, ?, created_at from visits where id = ? returning id
                """, UUID.class, dishId, score, position, visitId);
    }

}
