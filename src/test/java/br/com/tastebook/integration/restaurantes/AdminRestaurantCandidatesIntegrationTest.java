package br.com.tastebook.integration.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
@AutoConfigureMockMvc
class AdminRestaurantCandidatesIntegrationTest {

    private static final String ROUTE = "/api/admin/restaurant-candidates";
    private static final int PALMAS = 1721000;
    private static final int PIZZA = 10;
    private static final int OUTROS = 17;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    private UUID adminId;

    @BeforeEach
    void createAdmin() {
        adminId = TestUsers.newAdmin(jdbc, "candidatos");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from restaurant_candidates");
        jdbc.update("delete from restaurants where name = 'Aprovado'");
        jdbc.update("delete from auth.users where id = ?", adminId);
    }

    @Test
    void adminImportsNewCandidatesAsPending() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Pizzaria Um", PIZZA), item("2", "Bar Dois", OUTROS))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.received").value(2))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.ignored").value(0));

        assertThat(jdbc.queryForObject(
                "select count(*) from restaurant_candidates where status = 'pending'", Integer.class)).isEqualTo(2);
    }

    @Test
    void reimportIgnoresPendingCandidateWithoutChangingIt() throws Exception {
        importBatch(item("1", "Original", PIZZA));

        importBatch(item("1", "Trocado", OUTROS));

        assertThat(jdbc.queryForObject("select name from restaurant_candidates", String.class)).isEqualTo("Original");
        assertThat(jdbc.queryForObject("select cuisine_id from restaurant_candidates", Short.class))
                .isEqualTo((short) PIZZA);
    }

    @Test
    void reimportIgnoresApprovedCandidateWithoutChangingIt() throws Exception {
        importBatch(item("1", "Aprovado", PIZZA));
        jdbc.update("update restaurant_candidates set status = 'approved', restaurant_id = ?",
                jdbc.queryForObject("""
                        insert into restaurants (name, address, neighborhood, postal_code, city_id, lat, lng, cuisine_id)
                        values ('Aprovado', 'Rua 1', 'Centro', '77001000', 1721000, -10, -48, 1)
                        returning id
                        """, UUID.class));

        assertCreatedAndIgnored(importBatch(item("1", "Trocado", OUTROS)), 0, 1);
        assertThat(jdbc.queryForObject("select status from restaurant_candidates", String.class)).isEqualTo("approved");
        assertThat(jdbc.queryForObject("select name from restaurant_candidates", String.class)).isEqualTo("Aprovado");
    }

    @Test
    void reimportDoesNotBringBackDiscardedCandidate() throws Exception {
        importBatch(item("1", "Descartado", PIZZA));
        jdbc.update("update restaurant_candidates set status = 'discarded'");

        assertCreatedAndIgnored(importBatch(item("1", "Descartado", PIZZA)), 0, 1);
        assertThat(jdbc.queryForObject("select status from restaurant_candidates", String.class))
                .isEqualTo("discarded");
    }

    @Test
    void repeatedItemInSameBatchIsIgnoredAfterTheFirst() throws Exception {
        MvcResult result = importBatch(item("1", "Primeiro", PIZZA), item("1", "Segundo", OUTROS));

        assertCreatedAndIgnored(result, 1, 1);
        assertThat(jdbc.queryForObject("select name from restaurant_candidates", String.class)).isEqualTo("Primeiro");
    }

    @Test
    void simultaneousBatchesWithSameKeysDoNotFailAndCountEachKeyOnce() throws Exception {
        String first = batch(item("1", "Um", PIZZA), item("2", "Dois", PIZZA), item("3", "Três", PIZZA));
        String second = batch(item("3", "Três", PIZZA), item("2", "Dois", PIZZA), item("1", "Um", PIZZA));

        CompletableFuture<MvcResult> a = CompletableFuture.supplyAsync(() -> perform(request(post(ROUTE), first)).andReturn());
        CompletableFuture<MvcResult> b = CompletableFuture.supplyAsync(() -> perform(request(post(ROUTE), second)).andReturn());
        MvcResult resultA = a.get(10, TimeUnit.SECONDS);
        MvcResult resultB = b.get(10, TimeUnit.SECONDS);

        assertThat(resultA.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultB.getResponse().getStatus()).isEqualTo(200);
        assertThat(created(resultA) + created(resultB)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from restaurant_candidates", Integer.class)).isEqualTo(3);
    }

    @Test
    void batchWaitingOnAnotherPendingInsertIgnoresItAndStillSucceeds() throws Exception {
        MvcResult result = whileAnotherInsertIsPending("2", request(post(ROUTE),
                batch(item("1", "Um", PIZZA), item("2", "Dois", PIZZA))));

        assertCreatedAndIgnored(result, 1, 1);
    }

    @Test
    void unknownCityReturns422AndNothingIsSaved() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Valido", PIZZA), item("2", "Cidade", PIZZA, 9999999))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Cidade não encontrada"));

        assertThat(count()).isZero();
    }

    @Test
    void unknownCuisineReturns422AndNothingIsSaved() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Valido", PIZZA), item("2", "Tipo", 999))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Tipo de comida não encontrado"));

        assertThat(count()).isZero();
    }

    @Test
    void invalidItemAfterValidOnesReturns400AndNothingIsSaved() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Valido", PIZZA), item("2", "Lat", PIZZA)
                .replace("\"lat\": -10", "\"lat\": 91"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").exists());

        assertThat(count()).isZero();
    }

    @Test
    void emptyBatchReturns400() throws Exception {
        perform(request(post(ROUTE), "{\"items\": []}")).andExpect(status().isBadRequest());
    }

    @Test
    void batchOfOneItemIsAccepted() throws Exception {
        assertCreatedAndIgnored(importBatch(item("1", "Um", PIZZA)), 1, 0);
    }

    @Test
    void batchOfTwentyFiveItemsIsAccepted() throws Exception {
        perform(request(post(ROUTE), batchOf(25))).andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(25));
    }

    @Test
    void batchOfTwentySixItemsReturns400AndNothingIsSaved() throws Exception {
        perform(request(post(ROUTE), batchOf(26))).andExpect(status().isBadRequest());

        assertThat(count()).isZero();
    }

    @Test
    void nullItemReturns400AndNotAServerError() throws Exception {
        perform(request(post(ROUTE), "{\"items\": [null]}")).andExpect(status().isBadRequest());
    }

    @Test
    void sourceOutsideTheClosedListReturns400() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Um", PIZZA).replace("\"source\": \"overture\"",
                "\"source\": \"google\""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankOptionalAddressReturns400() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Um", PIZZA).replace("\"lat\"",
                "\"address\": \"   \", \"lat\""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confidenceOutOfRangeReturns400() throws Exception {
        perform(request(post(ROUTE), batch(item("1", "Um", PIZZA).replace("0.85", "1.5"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sqlAndHtmlAreStoredAsPlainText() throws Exception {
        String name = "<b>Bar</b>'; drop table restaurants; --";

        assertCreatedAndIgnored(importBatch(item("1", name, PIZZA)), 1, 0);

        assertThat(jdbc.queryForObject("select name from restaurant_candidates", String.class)).isEqualTo(name);
    }

    @Test
    void oversizedBodyReturns413AndNothingIsSaved() throws Exception {
        String padding = "x".repeat(17 * 1024);

        perform(request(post(ROUTE), "{\"items\": [], \"padding\": \"" + padding + "\"}"))
                .andExpect(status().is(413));

        assertThat(count()).isZero();
    }

    @Test
    void candidatesDoNotAppearInRestaurantSearch() throws Exception {
        importBatch(item("1", "Candidato Escondido", PIZZA));

        mockMvc.perform(get("/api/restaurants").param("q", "Escondido")
                        .with(TestUsers.user(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void clientSuppliedStatusIdAndDatesHaveNoEffect() throws Exception {
        UUID fakeId = UUID.randomUUID();
        String body = item("1", "Um", PIZZA).replace("\"source\"", "\"id\": \"" + fakeId + "\", "
                + "\"status\": \"approved\", \"createdAt\": \"2000-01-01T00:00:00Z\", "
                + "\"updatedAt\": \"2000-01-01T00:00:00Z\", \"source\"");

        assertCreatedAndIgnored(importBatch(body), 1, 0);

        assertThat(jdbc.queryForObject("select status from restaurant_candidates", String.class)).isEqualTo("pending");
        assertThat(jdbc.queryForObject(
                "select count(*) from restaurant_candidates where id = ?", Integer.class, fakeId)).isZero();
        assertThat(jdbc.queryForObject(
                "select created_at > timestamptz '2001-01-01 00:00:00+00' from restaurant_candidates",
                Boolean.class)).isTrue();
    }

    @Test
    void postalCodeFromImportKeepsEightDigitsAndGenericBecomesEmpty() throws Exception {
        importBatch(item("1", "Com CEP", PIZZA).replace("\"source\"", "\"postalCode\": \"77001-000\", \"source\""),
                item("2", "CEP Generico", PIZZA).replace("\"source\"", "\"postalCode\": \"77000-000\", \"source\""));

        assertThat(jdbc.queryForObject(
                "select postal_code from restaurant_candidates where source_id = '1'", String.class))
                .isEqualTo("77001000");
        assertThat(jdbc.queryForObject(
                "select postal_code from restaurant_candidates where source_id = '2'", String.class))
                .isNull();
    }

    @Test
    void routeWithoutTokenReturns401AndWithoutAdminReturns403() throws Exception {
        mockMvc.perform(post(ROUTE).contentType(MediaType.APPLICATION_JSON).content(batch(item("1", "Um", PIZZA))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(ROUTE).with(TestUsers.user(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(batch(item("1", "Um", PIZZA))))
                .andExpect(status().isForbidden());
    }

    private MvcResult importBatch(String... items) {
        return perform(request(post(ROUTE), batch(items))).andReturn();
    }

    private void assertCreatedAndIgnored(MvcResult result, int created, int ignored) {
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(created(result)).isEqualTo(created);
        assertThat(ignored(result)).isEqualTo(ignored);
    }

    private int created(MvcResult result) {
        return JsonPath.read(body(result), "$.created");
    }

    private int ignored(MvcResult result) {
        return JsonPath.read(body(result), "$.ignored");
    }

    private String body(MvcResult result) {
        return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from restaurant_candidates", Integer.class);
    }

    private MvcResult whileAnotherInsertIsPending(String sourceId, MockHttpServletRequestBuilder request)
            throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    insert into restaurant_candidates (source, source_id, name, city_id, cuisine_id, lat, lng, confidence)
                    values ('overture', '%s', 'Pendente', %d, %d, -10, -48, 0.9)
                    """.formatted(sourceId, PALMAS, PIZZA));
            CompletableFuture<MvcResult> response = CompletableFuture.supplyAsync(() -> perform(request).andReturn());
            awaitBlockedWrite();
            connection.commit();
            connection.setAutoCommit(true);
            return response.get(10, TimeUnit.SECONDS);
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
        throw new AssertionError("A escrita concorrente não chegou a esperar pelo índice");
    }

    private MockHttpServletRequestBuilder request(MockHttpServletRequestBuilder builder, String body) {
        return builder.with(TestUsers.user(adminId)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) {
        try {
            return mockMvc.perform(request);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String item(String sourceId, String name, int cuisineId) {
        return item(sourceId, name, cuisineId, PALMAS);
    }

    private static String item(String sourceId, String name, int cuisineId, int cityId) {
        return """
                {"source": "overture", "sourceId": "%s", "name": "%s", "cityId": %d, "cuisineId": %d,
                 "lat": -10, "lng": -48, "confidence": 0.85}
                """.formatted(sourceId, name, cityId, cuisineId);
    }

    private static String batch(String... items) {
        return "{\"items\": [" + String.join(",", items) + "]}";
    }

    private static String batchOf(int size) {
        List<String> items = new ArrayList<>();
        for (int index = 0; index < size; index++) {
            items.add(item("local-" + index, "Local " + index, PIZZA));
        }
        return batch(items.toArray(String[]::new));
    }

}
