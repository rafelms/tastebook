package br.com.tastebook.integration.feed;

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
import java.util.Map;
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
class FeedIntegrationTest {

    private static final String FEED = "/api/feed";
    private static final Instant BASE = Instant.parse("2026-12-01T12:00:00.000500Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private UUID userId;
    private UUID restaurantId;

    @BeforeEach
    void createUserAndRestaurant() {
        userId = TestUsers.newProfile(jdbc, "feed");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Do Feed");
    }

    @Test
    void emptyFeedHasNoItemsAndNoCursor() throws Exception {
        page(null, 20).andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.nextCursor").value((Object) null));
    }

    @Test
    void publishedVisitIsOnTopWithTheSameShapeAsWhoWentThere() throws Exception {
        visit(BASE);
        mockMvc.perform(post("/api/visits").with(user(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\": \"" + restaurantId
                                + "\", \"stars\": 5, \"dishes\": [{\"name\": \"Temaki\", \"score\": 95},"
                                + " {\"name\": \"Arroz\"}]}"))
                .andExpect(status().isCreated());

        String feed = body(page(null, 20));
        String restaurantVisits = body(mockMvc.perform(
                get("/api/restaurants/{id}/visits", restaurantId).with(user(userId))));

        assertThat(JsonPath.<Integer>read(feed, "$.items[0].stars")).isEqualTo(5);
        assertThat(JsonPath.<List<String>>read(feed, "$.items[0].dishes[*].name"))
                .containsExactly("Temaki", "Arroz");
        assertThat(JsonPath.<List<Map<String, Object>>>read(feed, "$.items"))
                .isEqualTo(JsonPath.<List<Map<String, Object>>>read(restaurantVisits, "$.items"));
    }

    @Test
    void pagesCrossEqualAndMicrosecondApartDates() throws Exception {
        for (int i = 0; i < 4; i++) {
            visit(BASE);
        }
        visit(BASE.plus(1, ChronoUnit.MICROS));
        visit(BASE.minus(1, ChronoUnit.MICROS));

        for (int size : new int[] {1, 2, 3}) {
            assertThat(allIds(size)).isEqualTo(visibleIds());
        }
    }

    @Test
    void visitPublishedBetweenPagesDoesNotShiftTheNextPage() throws Exception {
        UUID older = visit(BASE);
        visit(BASE.plusSeconds(60));
        String first = body(page(null, 1));
        visit(BASE.plusSeconds(120));

        page(JsonPath.read(first, "$.nextCursor"), 1)
                .andExpect(jsonPath("$.items[*].id").value(contains(older.toString())));
    }

    @Test
    void hiddenRestaurantsNeverShortenAPageAndComeBackWhenReactivated() throws Exception {
        UUID hidden = TestRestaurants.newRestaurant(jdbc, "Oculto");
        for (int i = 0; i < 5; i++) {
            visit(BASE.plusSeconds(i));
        }
        for (int i = 0; i < 60; i++) {
            TestVisits.newVisit(jdbc, userId, hidden, BASE.plusSeconds(100 + i));
        }
        visit(BASE.plusSeconds(500));
        TestVisits.newVisit(jdbc, userId, hidden, BASE.plusSeconds(2));
        jdbc.update("update restaurants set status = 'hidden' where id = ?", hidden);

        page(null, 4).andExpect(jsonPath("$.items.length()").value(4))
                .andExpect(jsonPath("$.nextCursor").isNotEmpty());
        assertThat(allIds(4)).hasSize(6).isEqualTo(visibleIds());

        jdbc.update("update restaurants set status = 'active' where id = ?", hidden);
        entityManagerFactory.getCache().evictAll();
        assertThat(allIds(50)).hasSize(67).isEqualTo(visibleIds());
    }

    @Test
    void cursorSurvivesTheDeletionOfTheAccountItPointsTo() throws Exception {
        UUID leaving = TestUsers.newProfile(jdbc, "sai");
        UUID older = visit(BASE);
        TestVisits.newVisit(jdbc, leaving, restaurantId, BASE.plusSeconds(60));
        String first = body(page(null, 1));
        jdbc.update("delete from auth.users where id = ?", leaving);

        page(JsonPath.read(first, "$.nextCursor"), 1)
                .andExpect(jsonPath("$.items[*].id").value(contains(older.toString())));
        page(null, 20).andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void foreignTamperedHugeAndInvalidRequestsReturn400() throws Exception {
        visit(BASE);
        visit(BASE);
        String visits = "/api/restaurants/{id}/visits";
        String feedCursor = JsonPath.read(body(page(null, 1)), "$.nextCursor");
        String otherCursor = JsonPath.read(body(mockMvc.perform(
                get(visits, restaurantId).with(user(userId)).param("size", "1"))), "$.nextCursor");
        String tampered = (feedCursor.startsWith("A") ? "B" : "A") + feedCursor.substring(1);

        for (String cursor : new String[] {otherCursor, tampered, "A".repeat(5000), "'; drop table visits; --"}) {
            page(cursor, 1).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get(visits, restaurantId).with(user(userId)).param("cursor", feedCursor))
                .andExpect(status().isBadRequest());
        page(null, 0).andExpect(status().isBadRequest());
        page(null, 51).andExpect(status().isBadRequest());
        mockMvc.perform(get(FEED)).andExpect(status().isUnauthorized());
    }

    @Test
    void readingIsLimitedPerUser() throws Exception {
        int status = 200;
        for (int i = 0; i < 300 && status == 200; i++) {
            status = page(null, 1).andReturn().getResponse().getStatus();
        }
        assertThat(status).isEqualTo(429);
        for (String route : new String[] {"/api/restaurants/{id}/visits", "/api/restaurants/{id}/dishes"}) {
            mockMvc.perform(get(route, restaurantId).with(user(userId))).andExpect(status().isOk());
        }
        mockMvc.perform(get(FEED).with(user(TestUsers.newProfile(jdbc, "outra")))).andExpect(status().isOk());
    }

    @Test
    void numberOfQueriesDoesNotGrowWithThePage() throws Exception {
        for (int i = 0; i < 12; i++) {
            UUID author = TestUsers.newProfile(jdbc, "autora." + i);
            UUID restaurant = TestRestaurants.newRestaurant(jdbc, "R" + i);
            UUID visitId = TestVisits.newVisit(jdbc, author, restaurant, BASE.plusSeconds(i));
            TestVisits.rate(jdbc, visitId, TestVisits.newDish(jdbc, restaurant, "Prato", author), 50, 0);
        }

        assertThat(statements(10)).isEqualTo(statements(2));
    }

    private long statements(int size) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        String body = body(page(null, size));
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        assertThat(JsonPath.<List<Object>>read(body, "$.items")).hasSize(size);
        return count;
    }

    private List<String> visibleIds() {
        return jdbc.queryForList("""
                select v.id::text from visits v join restaurants r on r.id = v.restaurant_id
                where r.status = 'active' order by v.created_at desc, v.id desc
                """, String.class);
    }

    private List<String> allIds(int size) throws Exception {
        List<String> ids = new ArrayList<>();
        String cursor = null;
        do {
            String body = body(page(cursor, size));
            cursor = JsonPath.read(body, "$.nextCursor");
            List<String> items = JsonPath.read(body, "$.items[*].id");
            if (cursor != null) {
                assertThat(items).hasSize(size);
            }
            ids.addAll(items);
        } while (cursor != null);
        return ids;
    }

    private UUID visit(Instant createdAt) {
        return TestVisits.newVisit(jdbc, userId, restaurantId, createdAt);
    }

    private ResultActions page(String cursor, int size) throws Exception {
        var request = get(FEED).with(user(userId)).param("size", String.valueOf(size));
        return mockMvc.perform(cursor == null ? request : request.param("cursor", cursor));
    }

    private String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

}
