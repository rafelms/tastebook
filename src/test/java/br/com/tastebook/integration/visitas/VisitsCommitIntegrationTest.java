package br.com.tastebook.integration.visitas;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import java.sql.Connection;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
class VisitsCommitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    private UUID authorId;
    private UUID restaurantId;

    @BeforeEach
    void createAuthorAndRestaurant() {
        authorId = TestUsers.newProfile(jdbc, "simultanea");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Simultâneo");
    }

    @AfterEach
    void cleanUp() {
        jdbc.execute("drop trigger if exists dish_ratings_falha on dish_ratings");
        jdbc.execute("drop function if exists public.falha_na_nota");
        jdbc.update("delete from visits where restaurant_id = ?", restaurantId);
        jdbc.update("delete from restaurants where id = ?", restaurantId);
        jdbc.update("delete from auth.users where id = ?", authorId);
    }

    @Test
    void sameNewDishBeingCreatedElsewhereIsReused() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate(insertDish("Temaki"));
            CompletableFuture<Integer> response = publishInBackground("{\"name\": \"temaki\", \"score\": 90}");
            awaitBlockedWrite();
            connection.commit();
            connection.setAutoCommit(true);

            assertThat(response.get(10, TimeUnit.SECONDS)).isEqualTo(201);
        }
        assertThat(count("select count(*) from dishes where restaurant_id = ?")).isEqualTo(1);
    }

    @Test
    void dishesAreWrittenInNameOrderWhateverTheSentOrder() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate(insertDish("Abacate"));
            CompletableFuture<Integer> response =
                    publishInBackground("{\"name\": \"Zebu\"}, {\"name\": \"Abacate\"}");
            awaitBlockedWrite();
            statement.execute("set local lock_timeout = '2s'");
            statement.executeUpdate(insertDish("Zebu"));
            connection.commit();
            connection.setAutoCommit(true);

            assertThat(response.get(10, TimeUnit.SECONDS)).isEqualTo(201);
        }
        assertThat(count("select count(*) from dishes where restaurant_id = ?")).isEqualTo(2);
    }

    @Test
    void failureAfterTheDishesLeavesNothingBehind() throws Exception {
        jdbc.execute("""
                create function public.falha_na_nota() returns trigger language plpgsql
                as $$ begin raise exception 'falha provocada'; end $$
                """);
        jdbc.execute("""
                create trigger dish_ratings_falha before insert on dish_ratings
                for each row execute function public.falha_na_nota()
                """);

        assertThat(publish("{\"name\": \"Prato Novo\"}")).isEqualTo(500);
        assertThat(count("select count(*) from dishes where restaurant_id = ?")).isZero();
        assertThat(count("select count(*) from visits where restaurant_id = ?")).isZero();
    }

    private String insertDish(String name) {
        return "insert into dishes (restaurant_id, name) values ('%s', '%s')".formatted(restaurantId, name);
    }

    private CompletableFuture<Integer> publishInBackground(String dishes) {
        return CompletableFuture.supplyAsync(() -> publish(dishes));
    }

    private int publish(String dishes) {
        try {
            return mockMvc.perform(post("/api/visits").with(user(authorId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"restaurantId\": \"%s\", \"stars\": 4, \"dishes\": [%s]}"
                                    .formatted(restaurantId, dishes)))
                    .andReturn().getResponse().getStatus();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void awaitBlockedWrite() throws InterruptedException {
        for (int attempt = 0; attempt < 200; attempt++) {
            Integer blocked = jdbc.queryForObject(
                    "select count(*) from pg_stat_activity where wait_event_type = 'Lock'", Integer.class);
            if (blocked > 0) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("A escrita concorrente não chegou a esperar pelo prato");
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class, restaurantId);
    }

}
