package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import br.com.tastebook.support.TestVisits;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class DishesIntegrationTest {

    private static final String ROUTE = "/api/restaurants/{id}/dishes";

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
        userId = TestUsers.newProfile(jdbc, "cardapio");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Cardápio");
    }

    @Test
    void ordersByRatingThenCountThenNameWithUnratedLast() throws Exception {
        rated("Sem nota", (Integer) null);
        rated("Zeta", 80, 80);
        rated("Beta", 80);
        rated("Álamo", 80);
        rated("Melhor", 90, 100);

        menu("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].name").value(contains("Melhor", "Zeta", "Álamo", "Beta", "Sem nota")))
                .andExpect(jsonPath("$.items[0].rating").value(95))
                .andExpect(jsonPath("$.items[0].ratingCount").value(2))
                .andExpect(jsonPath("$.items[0].addedBy.username").value("cardapio"))
                .andExpect(jsonPath("$.items[0].addedBy.id").doesNotExist())
                .andExpect(jsonPath("$.items[4].rating").value((Object) null))
                .andExpect(jsonPath("$.items[4].ratingCount").value(0))
                .andExpect(jsonPath("$.totalItems").value(5));
        mockMvc.perform(get(ROUTE, restaurantId).with(user(userId)).param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.items[*].name").value(contains("Álamo", "Beta")))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void termFiltersAndPutsNamesStartingWithItFirst() throws Exception {
        rated("Bolo de pão", 100);
        rated("Pão de queijo", 50);
        rated("Suco", 100);

        menu("PAO").andExpect(jsonPath("$.items[*].name").value(contains("Pão de queijo", "Bolo de pão")));
        menu("p").andExpect(jsonPath("$.totalItems").value(2));
    }

    @Test
    void blankMeaninglessLongOrControlTermReturns400() throws Exception {
        for (String term : new String[] {"   ", "\u0301", "a".repeat(81), "su\tco", "suco\u202E"}) {
            menu(term).andExpect(status().isBadRequest());
        }
        mockMvc.perform(get(ROUTE, restaurantId).with(user(userId))).andExpect(status().isOk());
    }

    @Test
    void termIsCleanedLikeADishName() throws Exception {
        rated("Arroz Doce", 80);
        rated("Temaki", 80);
        rated("Bolo \uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08", 80);

        menu("Arroz\u00A0Doce").andExpect(jsonPath("$.items[*].name").value(contains("Arroz Doce")));
        menu("Te\u200Bmaki").andExpect(jsonPath("$.items[*].name").value(contains("Temaki")));
        menu("\uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08").andExpect(jsonPath("$.totalItems").value(1));
        for (String term : new String[] {"\u200B", "\u00A0\u2060", "Te\u200Bmaki\u202E"}) {
            menu(term).andExpect(status().isBadRequest());
        }
    }

    @Test
    void wildcardsSqlAndHtmlAreSearchedAsText() throws Exception {
        rated("100% cacau", 80);
        rated("Comum", 80);

        menu("%").andExpect(jsonPath("$.items[*].name").value(contains("100% cacau")));
        for (String term : new String[] {"_", "'; drop table dishes; --", "<script>"}) {
            menu(term).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        }
        assertThat(jdbc.queryForObject("select count(*) from dishes", Integer.class)).isEqualTo(2);
    }

    @Test
    void deletedCreatorBecomesNull() throws Exception {
        UUID creator = TestUsers.newProfile(jdbc, "apagado");
        TestVisits.newDish(jdbc, restaurantId, "Órfão", creator);
        jdbc.update("delete from auth.users where id = ?", creator);

        menu("").andExpect(jsonPath("$.items[0].name").value("Órfão"))
                .andExpect(jsonPath("$.items[0].addedBy").value((Object) null));
    }

    @Test
    void hiddenAndUnknownRestaurantsReturnTheSame404() throws Exception {
        jdbc.update("update restaurants set status = 'hidden' where id = ?", restaurantId);

        for (UUID id : new UUID[] {restaurantId, UUID.randomUUID()}) {
            mockMvc.perform(get(ROUTE, id).with(user(userId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Restaurante não encontrado"));
        }
    }

    @Test
    void invalidPageTokenlessAndOverLimitRequests() throws Exception {
        mockMvc.perform(get(ROUTE, restaurantId)).andExpect(status().isUnauthorized());
        for (String[] param : new String[][] {{"size", "51"}, {"size", "0"}, {"page", "-1"}, {"page", "501"}}) {
            mockMvc.perform(get(ROUTE, restaurantId).with(user(userId)).param(param[0], param[1]))
                    .andExpect(status().isBadRequest());
        }
        int status = 200;
        for (int i = 0; i < 300 && status == 200; i++) {
            status = menu("").andReturn().getResponse().getStatus();
        }
        assertThat(status).isEqualTo(429);
    }

    @Test
    void numberOfQueriesDoesNotGrowWithThePage() throws Exception {
        for (int i = 0; i < 12; i++) {
            UUID creator = TestUsers.newProfile(jdbc, "criador." + i);
            TestVisits.newDish(jdbc, restaurantId, "Prato " + i, creator);
        }

        assertThat(statements(10)).isEqualTo(statements(2));
    }

    private long statements(int size) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        String body = mockMvc.perform(get(ROUTE, restaurantId).with(user(userId)).param("size", String.valueOf(size)))
                .andReturn().getResponse().getContentAsString();
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        assertThat(JsonPath.<List<Object>>read(body, "$.items")).hasSize(size);
        return count;
    }

    private void rated(String name, Integer... scores) {
        UUID dishId = TestVisits.newDish(jdbc, restaurantId, name, userId);
        for (Integer score : scores) {
            UUID visitId = TestVisits.newVisit(jdbc, userId, restaurantId, Instant.now());
            TestVisits.rate(jdbc, visitId, dishId, score, 0);
        }
    }

    private ResultActions menu(String term) throws Exception {
        return mockMvc.perform(get(ROUTE, restaurantId).with(user(userId)).param("q", term));
    }

}
