package br.com.tastebook.integration.visitas;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
class VisitsIntegrationTest {

    private static final String ROUTE = "/api/visits";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private UUID authorId;
    private UUID restaurantId;

    @BeforeEach
    void createAuthorAndRestaurant() {
        authorId = TestUsers.newProfile(jdbc, "ana");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Sushi do Lago");
    }

    @Test
    void publishReturns201WithTheVisitAndDishesInTheSentOrder() throws Exception {
        ResultActions result = publish(body(4, "  Muito bom  ", """
                {"name": " Temaki ", "score": 95}, {"name": "Arroz"}, {"name": "Missoshiru", "score": 0}
                """));

        String id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        result.andExpect(status().isCreated())
                .andExpect(header().string("Location", ROUTE + "/" + id))
                .andExpect(jsonPath("$.author.username").value("ana"))
                .andExpect(jsonPath("$.author.displayName").value("ana"))
                .andExpect(jsonPath("$.author.avatarColor").value(0))
                .andExpect(jsonPath("$.author.id").doesNotExist())
                .andExpect(jsonPath("$.restaurant.id").value(restaurantId.toString()))
                .andExpect(jsonPath("$.restaurant.name").value("Sushi do Lago"))
                .andExpect(jsonPath("$.restaurant.neighborhood").value("Centro"))
                .andExpect(jsonPath("$.stars").value(4))
                .andExpect(jsonPath("$.comment").value("Muito bom"))
                .andExpect(jsonPath("$.dishes[0].name").value("Temaki"))
                .andExpect(jsonPath("$.dishes[0].score").value(95))
                .andExpect(jsonPath("$.dishes[1].name").value("Arroz"))
                .andExpect(jsonPath("$.dishes[2].name").value("Missoshiru"))
                .andExpect(jsonPath("$.dishes[2].score").value(0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
        assertThat(jdbc.queryForList("""
                select d.name from dish_ratings r join dishes d on d.id = r.dish_id order by r.position
                """, String.class)).containsExactly("Temaki", "Arroz", "Missoshiru");
        assertThat(jdbc.queryForList("select score from dish_ratings order by position", Integer.class))
                .containsExactly(95, null, 0);
        assertThat(jdbc.queryForList("select position from dish_ratings order by position", Integer.class))
                .containsExactly(0, 1, 2);
    }

    @Test
    void existingDishKeepsNameAndCreatorAndTheRestaurantAverageChanges() throws Exception {
        publish(body(5, null, """
                {"name": "Lámen", "score": 90}
                """)).andExpect(status().isCreated());
        UUID other = TestUsers.newProfile(jdbc, "bia");

        publish(other, body(3, null, """
                {"name": "LAMEN", "score": 70}
                """)).andExpect(jsonPath("$.dishes[0].name").value("Lámen"));

        assertThat(jdbc.queryForObject("select count(*) from dishes", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select added_by from dishes", UUID.class)).isEqualTo(authorId);
        mockMvc.perform(get("/api/restaurants/{id}", restaurantId).with(user(other)))
                .andExpect(jsonPath("$.rating").value(80))
                .andExpect(jsonPath("$.ratingCount").value(2));
    }

    @Test
    void blankOrInvisibleCommentBecomesTheDefaultAndDishesAreOptional() throws Exception {
        for (String comment : new String[] {null, "", "   ", "\\u200b\\u00a0", "\\r\\n"}) {
            publish("""
                    {"restaurantId": "%s", "stars": 4%s}
                    """.formatted(restaurantId, comment == null ? "" : ", \"comment\": \"" + comment + "\""))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.comment").value("Visita registrada."))
                    .andExpect(jsonPath("$.dishes").isEmpty());
        }
    }

    @Test
    void invalidFieldsReturn400() throws Exception {
        publish("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.restaurantId").exists())
                .andExpect(jsonPath("$.errors.stars").exists());
        publish(body(6, "a".repeat(2001), """
                {"name": "   ", "score": 101}, {"name": "%s", "score": -1}
                """.formatted("x".repeat(81))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.stars").exists())
                .andExpect(jsonPath("$.errors.comment").exists())
                .andExpect(jsonPath("$.errors['dishes[0].name']").exists())
                .andExpect(jsonPath("$.errors['dishes[0].score']").exists())
                .andExpect(jsonPath("$.errors['dishes[1].name']").exists())
                .andExpect(jsonPath("$.errors['dishes[1].score']").exists());
        publish(body(0, null, "")).andExpect(status().isBadRequest());
        publish(body(4, null, "null")).andExpect(status().isBadRequest());
        publish(body(4, null, dishes(21))).andExpect(status().isBadRequest());
    }

    @Test
    void listAboveTheLimitIsRefusedWithoutValidatingEachItem() throws Exception {
        String items = String.join(",", java.util.Collections.nCopies(5000, "{}"));

        String response = publish(body(4, null, items))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A visita aceita no máximo 20 pratos"))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        assertThat(response.length()).isLessThan(500);
    }

    @Test
    void errorsAreCappedAtTwentyEntries() throws Exception {
        String items = String.join(",", java.util.Collections.nCopies(20, "{\"name\": \" \", \"score\": 101}"));

        publish(body(4, null, items))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(20));
    }

    @Test
    void decimalNumbersInProfileIntegerFieldsReturn400() throws Exception {
        for (String field : new String[] {"avatarColor", "cityId"}) {
            for (String value : new String[] {"2.0", "1.9"}) {
                updateProfile(field, value).andExpect(status().isBadRequest());
            }
        }
        updateProfile("cityId", "1721000.0").andExpect(status().isBadRequest());
        updateProfile("cityId", "1721000.9").andExpect(status().isBadRequest());
        updateProfile("cityId", "1721000").andExpect(status().isOk());
    }

    private ResultActions updateProfile(String field, String value) throws Exception {
        return mockMvc.perform(patch("/api/me").with(user(authorId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"" + field + "\": " + value + "}"));
    }

    @Test
    void decimalNumbersInIntegerFieldsReturn400() throws Exception {
        for (String score : new String[] {"9.5", "95.0", "\"9.5\""}) {
            publish(body(4, null, "{\"name\": \"Temaki\", \"score\": " + score + "}"))
                    .andExpect(status().isBadRequest());
        }
        publish("{\"restaurantId\": \"%s\", \"stars\": 4.5}".formatted(restaurantId))
                .andExpect(status().isBadRequest());
        UUID adminId = TestUsers.newAdmin(jdbc, "equipe");
        createRestaurantWithCuisine(adminId, "1.9").andExpect(status().isBadRequest());
        createRestaurantWithCuisine(adminId, "1").andExpect(status().isCreated());
        assertThat(jdbc.queryForObject("select count(*) from visits", Integer.class)).isZero();
    }

    @Test
    void repeatedDishReturns422() throws Exception {
        publish(body(4, null, """
                {"name": "Pão  de Queijo"}, {"name": "pao de queijo", "score": 50}
                """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("O mesmo prato aparece mais de uma vez na visita"));
    }

    @Test
    void namesThatLookTheSameBecomeOneDish() throws Exception {
        publish(body(4, null, "{\"name\": \"Arroz Doce\"}")).andExpect(status().isCreated());
        String[] variants = {"Arroz\\u00a0Doce", "Arroz\\u2009Doce", "Arroz\\u3000Doce", "Arroz\\u202fDoce",
                "Arroz  Doce", "Arroz Doce\\u200b", "Arroz\\u200c Doce", "Ar\\u200droz Doce", "\\u2060Arroz Doce",
                "\\ufeffArroz Doce", "Arroz Do\\u00adce", "Arroz Doce\\ufe0f"};

        for (int i = 0; i < variants.length; i++) {
            publish(TestUsers.newProfile(jdbc, "igual." + i), body(4, null, "{\"name\": \"" + variants[i] + "\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.dishes[0].name").value("Arroz Doce"));
        }

        assertThat(jdbc.queryForList("select name from dishes", String.class)).containsExactly("Arroz Doce");
    }

    @Test
    void temakiWithInvisibleSuffixesIsOneDish() throws Exception {
        String[] suffixes = {"", "\\u00a0", "\\u200b", "\\u200c", "\\u200d", "\\u200e", "\\u200f", "\\u2060",
                "\\ufeff", "\\u00ad", "\\ufe0f", "\\u061c"};

        for (int i = 0; i < suffixes.length; i++) {
            publish(TestUsers.newProfile(jdbc, "temaki." + i),
                    body(4, null, "{\"name\": \"Temaki" + suffixes[i] + "\"}"))
                    .andExpect(status().isCreated());
        }

        assertThat(jdbc.queryForList("select name from dishes", String.class)).containsExactly("Temaki");
    }

    @Test
    void emojisInDishNamesAreStoredIntact() throws Exception {
        String name = "Bolo \uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 \uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08 "
                + "\u2764\uFE0F 1\uFE0F\u20E3 "
                + "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC73\uDB40\uDC63\uDB40\uDC74\uDB40\uDC7F";

        publish(body(4, null, "{\"name\": \"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dishes[0].name").value(name));

        assertThat(jdbc.queryForObject("select name from dishes", String.class)).isEqualTo(name);
    }

    @Test
    void repetitionSizeAndBlankAreCheckedOnTheCleanedName() throws Exception {
        publish(body(4, null, "{\"name\": \"Temaki\"}, {\"name\": \"Temaki\\u200b\"}"))
                .andExpect(status().is(422));
        publish(body(4, null, "{\"name\": \"\\u200b\\u00a0\\u2060\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['dishes[0].name']").exists());
        publish(body(4, null, "{\"name\": \"" + "a".repeat(81) + "\\u200b\"}"))
                .andExpect(status().isBadRequest());
        publish(body(4, null, "{\"name\": \"\\u00a0" + "a".repeat(80) + "\\u200b\\u200b\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dishes[0].name").value("a".repeat(80)));
    }

    @Test
    void unknownAndHiddenRestaurantsReturnTheSame422() throws Exception {
        UUID hidden = TestRestaurants.newRestaurant(jdbc, "Oculto");
        jdbc.update("update restaurants set status = 'hidden' where id = ?", hidden);

        for (UUID id : List.of(hidden, UUID.randomUUID())) {
            publish("{\"restaurantId\": \"%s\", \"stars\": 4}".formatted(id))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath("$.detail").value("Restaurante não encontrado"));
        }
    }

    @Test
    void userWithoutProfileReturns422() throws Exception {
        publish(UUID.randomUUID(), body(4, null, ""))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Complete seu perfil antes de publicar uma visita"));
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(post(ROUTE).contentType(MediaType.APPLICATION_JSON).content(body(4, null, "")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bodyAboveTheLimitReturns413() throws Exception {
        publish(body(4, "a".repeat(17000), "")).andExpect(status().is(413));
    }

    @Test
    void largestValidVisitWithAccentsFitsInTheBodyLimit() throws Exception {
        String dishes = IntStream.range(10, 30)
                .mapToObj(i -> "{\"name\": \"" + i + "é".repeat(78) + "\", \"score\": 100}")
                .collect(Collectors.joining(", "));
        String body = body(5, "ã".repeat(2000), dishes);

        assertThat(body.getBytes(StandardCharsets.UTF_8).length).isLessThan(16 * 1024);
        publish(body).andExpect(status().isCreated());
    }

    @Test
    void sqlHtmlAndScriptAreStoredAsText() throws Exception {
        String dish = "<script>alert('x')</script>";
        String comment = "'; drop table visits; -- <b>oi</b>";

        publish(body(4, comment, "{\"name\": \"" + dish + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment").value(comment))
                .andExpect(jsonPath("$.dishes[0].name").value(dish));

        assertThat(jdbc.queryForObject("select comment from visits", String.class)).isEqualTo(comment);
        assertThat(jdbc.queryForObject("select name from dishes", String.class)).isEqualTo(dish);
    }

    @Test
    void dishNamesWithArraySpecialCharactersAreStoredUnchanged() throws Exception {
        String special = "Pão \\\"na chapa\\\", {com} \\\\ queijo";

        publish(body(4, null, "{\"name\": \"" + special + "\"}, {\"name\": \"NULL\"}"))
                .andExpect(status().isCreated());

        assertThat(jdbc.queryForList("select name from dishes order by name", String.class))
                .containsExactlyInAnyOrder("Pão \"na chapa\", {com} \\ queijo", "NULL");
    }

    @Test
    void forgedFieldsHaveNoEffect() throws Exception {
        UUID other = TestUsers.newProfile(jdbc, "bia");
        UUID forged = UUID.randomUUID();

        publish("""
                {"restaurantId": "%s", "stars": 4, "id": "%s", "authorId": "%s", "createdAt": "2000-01-01T00:00:00Z",
                 "author": {"username": "bia"}, "rating": 100, "dishes": [{"name": "Temaki", "id": "%s"}]}
                """.formatted(restaurantId, forged, other, forged))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author.username").value("ana"));

        assertThat(jdbc.queryForObject("select author_id from visits", UUID.class)).isEqualTo(authorId);
        assertThat(jdbc.queryForObject("""
                select count(*) from visits where id = ? or created_at < now() - interval '1 day'
                """, Integer.class, forged)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from dishes where id = ?", Integer.class, forged)).isZero();
    }

    @Test
    void eleventhVisitInAnHourReturns429() throws Exception {
        UUID userId = TestUsers.newProfile(jdbc, "limite");
        for (int i = 0; i < 10; i++) {
            publish(userId, body(4, null, "")).andExpect(status().isCreated());
        }

        publish(userId, body(4, null, "")).andExpect(status().isTooManyRequests());
    }

    @Test
    void numberOfQueriesDoesNotGrowWithTheDishes() throws Exception {
        long withOne = statementsToPublish(TestUsers.newProfile(jdbc, "um.prato"), dishes(1));
        long withTwenty = statementsToPublish(TestUsers.newProfile(jdbc, "vinte.pratos"), dishes(20));

        assertThat(withTwenty).isEqualTo(withOne);
    }

    private ResultActions createRestaurantWithCuisine(UUID adminId, String cuisineId) throws Exception {
        return mockMvc.perform(post("/api/admin/restaurants").with(user(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "A", "address": "B", "neighborhood": "C",
                         "postalCode": "77001000", "cityId": 1721000, "cuisineId": %s, "lat": -10, "lng": -48}
                        """.formatted(cuisineId)));
    }

    private long statementsToPublish(UUID userId, String dishes) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        publish(userId, body(4, null, dishes)).andExpect(status().isCreated());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private String dishes(int quantity) {
        return IntStream.range(0, quantity)
                .mapToObj(i -> "{\"name\": \"Prato " + i + "\", \"score\": 80}")
                .collect(Collectors.joining(", "));
    }

    private String body(int stars, String comment, String dishes) {
        return """
                {"restaurantId": "%s", "stars": %d, "comment": %s, "dishes": [%s]}
                """.formatted(restaurantId, stars, comment == null ? "null" : "\"" + comment + "\"", dishes);
    }

    private ResultActions publish(String body) throws Exception {
        return publish(authorId, body);
    }

    private ResultActions publish(UUID userId, String body) throws Exception {
        return mockMvc.perform(post(ROUTE).with(user(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

}
