package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class RestaurantsIntegrationTest {

    private static final String ROUTE = "/api/restaurants";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void searchPutsNamesStartingWithTheTermFirstThenAlphabetical() throws Exception {
        restaurant("Zé do Sushi", "Centro");
        restaurant("Árvore Sushi", "Centro");
        restaurant("Sushi Zen", "Centro");
        restaurant("Cantina", "Vila Sushi");

        search("SUSHI")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Sushi Zen"))
                .andExpect(jsonPath("$.items[1].name").value("Árvore Sushi"))
                .andExpect(jsonPath("$.items[2].name").value("Cantina"))
                .andExpect(jsonPath("$.items[3].name").value("Zé do Sushi"))
                .andExpect(jsonPath("$.items[0].city.name").value("Palmas"))
                .andExpect(jsonPath("$.items[0].cuisine.slug").value("japonesa"))
                .andExpect(jsonPath("$.items[0].neighborhood").value("Centro"))
                .andExpect(jsonPath("$.items[0].ratingCount").value(0))
                .andExpect(jsonPath("$.items[0].rating").value(nullValue()))
                .andExpect(jsonPath("$.items[0].address").doesNotExist())
                .andExpect(jsonPath("$.items[0].status").doesNotExist());
    }

    @Test
    void pageShowsPublicFieldsWithoutStatusOrDates() throws Exception {
        UUID id = restaurant("Sushi", "Centro");

        page(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.address").value("Rua 1 " + id))
                .andExpect(jsonPath("$.lat").value(-10.0))
                .andExpect(jsonPath("$.lng").value(-48.0))
                .andExpect(jsonPath("$.ratingCount").value(0))
                .andExpect(jsonPath("$.rating").value(nullValue()))
                .andExpect(jsonPath("$.status").doesNotExist())
                .andExpect(jsonPath("$.createdAt").doesNotExist())
                .andExpect(jsonPath("$.updatedAt").doesNotExist());
    }

    @Test
    void ratingIsTheAverageInTenthsIgnoringDishesWithoutScore() throws Exception {
        UUID id = restaurant("Sushi", "Centro");
        UUID dishId = dish(id, "Temaki");
        UUID otherDishId = dish(id, "Missoshiru");
        UUID visitId = visit(id, "ana");
        rate(visitId, dishId, 95);
        rate(visitId, otherDishId, null);
        rate(visit(id, "bia"), dishId, 80);

        page(id)
                .andExpect(jsonPath("$.rating").value(88))
                .andExpect(jsonPath("$.ratingCount").value(2));
        search("sushi")
                .andExpect(jsonPath("$.items[0].rating").value(88))
                .andExpect(jsonPath("$.items[0].ratingCount").value(2));
    }

    @Test
    void hiddenAndUnknownRestaurantsAreNotFoundTheSameWay() throws Exception {
        UUID hidden = restaurant("Sushi Oculto", "Centro");
        jdbc.update("update restaurants set status = 'hidden' where id = ?", hidden);

        search("oculto").andExpect(jsonPath("$.totalItems").value(0));
        for (UUID id : List.of(hidden, UUID.randomUUID())) {
            page(id)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Restaurante não encontrado"));
        }
    }

    @Test
    void shortLongOrMarkOnlyTermReturns400() throws Exception {
        for (String term : List.of("a", " a ", "\u0301\u0301", "e\u0301", "\u00A0\u00A0", "x".repeat(121))) {
            search(term).andExpect(status().isBadRequest());
        }
        search("   ").andExpect(status().isBadRequest());
        for (String term : List.of("a", " a ", "x".repeat(121))) {
            search(term)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Parâmetros inválidos"))
                    .andExpect(jsonPath("$.errors['search.q']").exists());
        }
        perform(get(ROUTE)).andExpect(status().isBadRequest());
        perform(get(ROUTE).param("q", "sushi").param("size", "51")).andExpect(status().isBadRequest());
        perform(get(ROUTE).param("q", "sushi").param("page", "-1")).andExpect(status().isBadRequest());
        perform(get(ROUTE + "/abc")).andExpect(status().isBadRequest());
        search("  " + "x".repeat(120) + "  ").andExpect(status().isOk());
    }

    @Test
    void markOnlyTermReturns400InCitiesAndInTheTeamList() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "equipe");
        restaurant("Sushi", "Centro");

        for (String term : List.of("\u0301\u0301", "\u00A0\u00A0")) {
            perform(get("/api/cities").param("q", term)).andExpect(status().isBadRequest());
        }
        for (String term : List.of("\u0301\u0301", "   ", "\u00A0\u00A0")) {
            mockMvc.perform(get("/api/admin/restaurants").param("q", term).with(user(adminId)))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(get("/api/admin/restaurants").param("q", "").with(user(adminId)))
                .andExpect(jsonPath("$.totalItems").value(1));
        mockMvc.perform(get("/api/admin/restaurants").param("q", "s").with(user(adminId)))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void sqlHtmlAndWildcardsAreSearchedAsText() throws Exception {
        restaurant("Sushi", "Centro");
        restaurant("<script>alert(1)</script>", "Centro");

        for (String term : List.of("' or '1'='1", "'; drop table restaurants; --", "%%", "__", "\uFF05\uFF05")) {
            search(term)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalItems").value(0));
        }
        search("<script>")
                .andExpect(jsonPath("$.items[0].name").value("<script>alert(1)</script>"));
        search("sushi").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void orderIsStableAcrossPagesWhenNamesAreEqual() throws Exception {
        for (int i = 0; i < 5; i++) {
            restaurant("Sushi", "Centro");
        }
        List<String> expected = jdbc.queryForList("select id::text from restaurants order by id", String.class);

        List<String> found = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            String body = perform(get(ROUTE).param("q", "sushi").param("size", "2").param("page", "" + page))
                    .andReturn().getResponse().getContentAsString();
            found.addAll(JsonPath.<List<String>>read(body, "$.items[*].id"));
        }

        assertThat(found).containsExactlyElementsOf(expected);
    }

    @Test
    void searchDoesNotQueryOncePerItem() throws Exception {
        restaurant("Sushi A", "Centro");
        long withOne = statementsToSearch();

        UUID other = restaurant("Sushi B", "Centro");
        jdbc.update("update restaurants set city_id = 3550308, cuisine_id = 2 where id = ?", other);
        rate(visit(other, "caio"), dish(other, "Pizza"), 70);
        restaurant("Sushi C", "Centro");

        assertThat(statementsToSearch()).isEqualTo(withOne);
    }

    @Test
    void routesWithoutTokenReturn401() throws Exception {
        mockMvc.perform(get(ROUTE).param("q", "sushi")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ROUTE + "/{id}", UUID.randomUUID())).andExpect(status().isUnauthorized());
    }

    @Test
    void searchAndPageHaveSeparateLimitsPerUser() throws Exception {
        UUID userId = UUID.randomUUID();

        assertThat(acceptedUntilLimit(userId, get(ROUTE).param("q", "sushi"), 200,
                RateLimitPolicy.RESTAURANT_PUBLIC_SEARCH)).isTrue();
        mockMvc.perform(get(ROUTE + "/{id}", UUID.randomUUID()).with(user(userId)))
                .andExpect(status().isNotFound());
        assertThat(acceptedUntilLimit(userId, get(ROUTE + "/{id}", UUID.randomUUID()), 404,
                RateLimitPolicy.RESTAURANT_VIEW)).isTrue();
    }

    private boolean acceptedUntilLimit(
            UUID userId, MockHttpServletRequestBuilder request, int accepted, RateLimitPolicy policy)
            throws Exception {
        for (long i = 0; i < policy.getCapacity() * 2; i++) {
            int status = mockMvc.perform(request.with(user(userId))).andReturn().getResponse().getStatus();
            if (status == 429) {
                return i >= policy.getCapacity() - 1;
            }
            assertThat(status).isEqualTo(accepted);
        }
        return false;
    }

    private long statementsToSearch() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        search("sushi").andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private ResultActions search(String term) throws Exception {
        return perform(get(ROUTE).param("q", term));
    }

    private ResultActions page(UUID id) throws Exception {
        return perform(get(ROUTE + "/{id}", id));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(user(UUID.randomUUID())));
    }

    private UUID restaurant(String name, String neighborhood) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into restaurants (id, name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values (?, ?, ?, ?, 1721000, -10, -48, 1)
                """, id, name, "Rua 1 " + id, neighborhood);
        return id;
    }

    private UUID dish(UUID restaurantId, String name) {
        return jdbc.queryForObject(
                "insert into dishes (restaurant_id, name) values (?, ?) returning id",
                UUID.class, restaurantId, name);
    }

    private UUID visit(UUID restaurantId, String username) {
        return jdbc.queryForObject(
                "insert into visits (author_id, restaurant_id, stars) values (?, ?, 4) returning id",
                UUID.class, TestUsers.newProfile(jdbc, username), restaurantId);
    }

    private void rate(UUID visitId, UUID dishId, Integer score) {
        jdbc.update("insert into dish_ratings (visit_id, dish_id, score) values (?, ?, ?)", visitId, dishId, score);
    }

}
