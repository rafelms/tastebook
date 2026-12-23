package br.com.tastebook.integration.visitas;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import br.com.tastebook.support.TestVisits;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class VisitListsIntegrationTest {

    private static final String VISITS = "/api/restaurants/{id}/visits";
    private static final String RATINGS = "/api/dishes/{id}/ratings";
    private static final Instant BASE = Instant.parse("2026-12-01T12:00:00.000500Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private UUID userId;
    private UUID restaurantId;
    private UUID dishId;

    @BeforeEach
    void createUserRestaurantAndDish() {
        userId = TestUsers.newProfile(jdbc, "leitora");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Quem já foi");
        dishId = TestVisits.newDish(jdbc, restaurantId, "Temaki", userId);
    }

    @Test
    void visitsComeNewestFirstWithDishesInTheVisitOrder() throws Exception {
        UUID second = TestVisits.newDish(jdbc, restaurantId, "Arroz", userId);
        UUID older = visit(BASE);
        UUID newer = visit(BASE.plusSeconds(60));
        TestVisits.rate(jdbc, newer, second, null, 1);
        TestVisits.rate(jdbc, newer, dishId, 95, 0);

        page(VISITS, restaurantId, null, 20).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains(newer.toString(), older.toString())))
                .andExpect(jsonPath("$.items[0].author.username").value("leitora"))
                .andExpect(jsonPath("$.items[0].restaurant.name").value("Quem já foi"))
                .andExpect(jsonPath("$.items[0].stars").value(4))
                .andExpect(jsonPath("$.items[0].dishes[*].name").value(contains("Temaki", "Arroz")))
                .andExpect(jsonPath("$.items[0].dishes[0].score").value(95))
                .andExpect(jsonPath("$.items[0].dishes[1].score").value((Object) null))
                .andExpect(jsonPath("$.items[1].dishes").isEmpty())
                .andExpect(jsonPath("$.nextCursor").value((Object) null));
    }

    @Test
    void ratingsListOnlyScoredOnesNewestFirst() throws Exception {
        UUID older = TestVisits.rate(jdbc, visit(BASE), dishId, 0, 0);
        TestVisits.rate(jdbc, visit(BASE.plusSeconds(30)), dishId, null, 0);
        UUID newerVisit = visit(BASE.plusSeconds(60));
        UUID newer = TestVisits.rate(jdbc, newerVisit, dishId, 95, 0);

        page(RATINGS, dishId, null, 20).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains(newer.toString(), older.toString())))
                .andExpect(jsonPath("$.items[0].visitId").value(newerVisit.toString()))
                .andExpect(jsonPath("$.items[0].author.username").value("leitora"))
                .andExpect(jsonPath("$.items[0].score").value(95))
                .andExpect(jsonPath("$.items[0].comment").value("Visita registrada."))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.items[1].score").value(0));
    }

    @Test
    void pagesCrossEqualAndMicrosecondApartDatesWithoutRepeatingOrSkipping() throws Exception {
        for (int i = 0; i < 4; i++) {
            TestVisits.rate(jdbc, visit(BASE), dishId, 50, 0);
        }
        TestVisits.rate(jdbc, visit(BASE.plus(1, ChronoUnit.MICROS)), dishId, 50, 0);
        TestVisits.rate(jdbc, visit(BASE.minus(1, ChronoUnit.MICROS)), dishId, 50, 0);

        for (int size : new int[] {1, 2, 3}) {
            assertThat(allIds(VISITS, restaurantId, size)).isEqualTo(jdbc.queryForList(
                    "select id::text from visits order by created_at desc, id desc", String.class));
            assertThat(allIds(RATINGS, dishId, size)).isEqualTo(jdbc.queryForList(
                    "select id::text from dish_ratings order by created_at desc, id desc", String.class));
        }
    }

    @Test
    void visitPublishedBetweenPagesDoesNotShiftTheNextPage() throws Exception {
        UUID older = visit(BASE);
        UUID newer = visit(BASE.plusSeconds(60));
        String first = body(page(VISITS, restaurantId, null, 1));
        mockMvc.perform(post("/api/visits").with(user(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\": \"" + restaurantId + "\", \"stars\": 5}"))
                .andExpect(status().isCreated());

        page(VISITS, restaurantId, JsonPath.read(first, "$.nextCursor"), 1)
                .andExpect(jsonPath("$.items[*].id").value(contains(older.toString())))
                .andExpect(jsonPath("$.nextCursor").value((Object) null));
        assertThat((String) JsonPath.read(first, "$.items[0].id")).isEqualTo(newer.toString());
    }

    @Test
    void foreignTamperedAndHugeCursorsReturn400() throws Exception {
        TestVisits.rate(jdbc, visit(BASE), dishId, 50, 0);
        TestVisits.rate(jdbc, visit(BASE), dishId, 50, 0);
        String visitsCursor = JsonPath.read(body(page(VISITS, restaurantId, null, 1)), "$.nextCursor");
        String ratingsCursor = JsonPath.read(body(page(RATINGS, dishId, null, 1)), "$.nextCursor");
        UUID other = TestRestaurants.newRestaurant(jdbc, "Outro");
        String tampered = (visitsCursor.startsWith("A") ? "B" : "A") + visitsCursor.substring(1);

        for (String cursor : new String[] {ratingsCursor, tampered, "A".repeat(5000), "'; drop table visits; --"}) {
            page(VISITS, restaurantId, cursor, 1).andExpect(status().isBadRequest());
        }
        page(VISITS, other, visitsCursor, 1).andExpect(status().isBadRequest());
        page(RATINGS, dishId, visitsCursor, 1).andExpect(status().isBadRequest());
    }

    @Test
    void invalidSizeAndTokenlessRequests() throws Exception {
        for (String route : new String[] {VISITS, RATINGS}) {
            UUID id = route.equals(VISITS) ? restaurantId : dishId;
            mockMvc.perform(get(route, id)).andExpect(status().isUnauthorized());
            page(route, id, null, 0).andExpect(status().isBadRequest());
            page(route, id, null, 51).andExpect(status().isBadRequest());
        }
    }

    @Test
    void hiddenAndUnknownResourcesReturn404AndPublishingStays422() throws Exception {
        jdbc.update("update restaurants set status = 'hidden' where id = ?", restaurantId);

        for (UUID id : new UUID[] {restaurantId, UUID.randomUUID()}) {
            page(VISITS, id, null, 20)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Restaurante não encontrado"));
        }
        for (UUID id : new UUID[] {dishId, UUID.randomUUID()}) {
            page(RATINGS, id, null, 20)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Prato não encontrado"));
        }
        mockMvc.perform(post("/api/visits").with(user(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\": \"" + restaurantId + "\", \"stars\": 5}"))
                .andExpect(status().is(422));
    }

    @Test
    void eachListHasItsOwnLimit() throws Exception {
        assertThat(exhaust(VISITS, restaurantId)).isEqualTo(429);
        page(RATINGS, dishId, null, 1).andExpect(status().isOk());
        page("/api/restaurants/{id}/dishes", restaurantId, null, 1).andExpect(status().isOk());

        assertThat(exhaust(RATINGS, dishId)).isEqualTo(429);
        page("/api/restaurants/{id}/dishes", restaurantId, null, 1).andExpect(status().isOk());
    }

    private int exhaust(String route, UUID id) throws Exception {
        int status = 200;
        for (int i = 0; i < 300 && status == 200; i++) {
            status = page(route, id, null, 1).andReturn().getResponse().getStatus();
        }
        return status;
    }

    @Test
    void numberOfQueriesDoesNotGrowWithThePage() throws Exception {
        for (int i = 0; i < 12; i++) {
            UUID author = TestUsers.newProfile(jdbc, "autora." + i);
            UUID visitId = TestVisits.newVisit(jdbc, author, restaurantId, BASE.plusSeconds(i));
            TestVisits.rate(jdbc, visitId, dishId, 50, 0);
            TestVisits.rate(jdbc, visitId,
                    TestVisits.newDish(jdbc, restaurantId, "Prato " + i, author), 60, 1);
        }

        assertThat(statements(VISITS, restaurantId, 10)).isEqualTo(statements(VISITS, restaurantId, 2));
        assertThat(statements(RATINGS, dishId, 10)).isEqualTo(statements(RATINGS, dishId, 2));
    }

    private long statements(String route, UUID id, int size) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        String body = body(page(route, id, null, size));
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        assertThat(JsonPath.<List<Object>>read(body, "$.items")).hasSize(size);
        return count;
    }

    private List<String> allIds(String route, UUID id, int size) throws Exception {
        List<String> ids = new ArrayList<>();
        String cursor = null;
        do {
            String body = body(page(route, id, cursor, size));
            ids.addAll(JsonPath.read(body, "$.items[*].id"));
            cursor = JsonPath.read(body, "$.nextCursor");
        } while (cursor != null);
        return ids;
    }

    private UUID visit(Instant createdAt) {
        return TestVisits.newVisit(jdbc, userId, restaurantId, createdAt);
    }

    private ResultActions page(String route, UUID id, String cursor, int size) throws Exception {
        var request = get(route, id).with(user(userId)).param("size", String.valueOf(size));
        return mockMvc.perform(cursor == null ? request : request.param("cursor", cursor));
    }

    private String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

}
