package br.com.tastebook.integration.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class AdminRestaurantCandidateValidationIntegrationTest {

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
        adminId = TestUsers.newAdmin(jdbc, "validacao");
    }

    @AfterEach
    void cleanUp() {
        jdbc.execute("drop trigger if exists b9_falha on public.restaurants");
        jdbc.execute("drop function if exists public.b9_falha()");
        jdbc.update("delete from restaurant_candidates where source_id like 'b9-%'");
        jdbc.update("delete from restaurants where name like 'B9%'");
        jdbc.update("delete from auth.users where id = ?", adminId);
    }

    @Test
    void listShowsPendingByDefaultWithWarningsForSameNameInCityAndCandidates() throws Exception {
        restaurant("B9 Padaria", "Rua 1", "Centro", "77001000", PALMAS);
        candidate("b9-a", "B9 Padaria", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        candidate("b9-b", "B9 Padaria", "Rua 2", null, null, PIZZA, PALMAS, "pending");
        candidate("b9-c", "B9 Padaria", "Rua 3", null, null, PIZZA, PALMAS, "discarded");

        String body = listByTerm("B9 Padaria");

        assertThat(JsonPath.<Integer>read(body, "$.totalItems")).isEqualTo(2);
        assertThat(JsonPath.<List<String>>read(body, "$.items[?(@.sourceId == 'b9-a')].warnings[*]")).containsExactlyInAnyOrder(
                "same_name_in_city", "same_name_and_address_in_city", "same_name_candidate");
        assertThat(JsonPath.<List<String>>read(body, "$.items[?(@.sourceId == 'b9-b')].warnings[*]")).containsExactlyInAnyOrder(
                "same_name_in_city", "same_name_candidate");
    }

    @Test
    void listFiltersByMissingFieldsCuisineAndStatus() throws Exception {
        candidate("b9-sem-bairro", "B9 Sem Bairro", "Rua 1", null, "77001000", PIZZA, PALMAS, "pending");
        candidate("b9-sem-cep", "B9 Sem CEP", "Rua 2", "Centro", null, OUTROS, PALMAS, "pending");
        candidate("b9-descartado", "B9 Descartado", "Rua 3", "Centro", "77001000", PIZZA, PALMAS, "discarded");

        assertThat(sourceIds("?missingNeighborhood=true&q=B9")).containsExactly("b9-sem-bairro");
        assertThat(sourceIds("?missingPostalCode=true&q=B9")).containsExactly("b9-sem-cep");
        assertThat(sourceIds("?cuisineId=10&q=B9")).containsExactly("b9-sem-bairro");
        assertThat(sourceIds("?status=discarded&q=B9")).containsExactly("b9-descartado");
    }

    @Test
    void searchWithWildcardCharactersMatchesOnlyLiterally() throws Exception {
        candidate("b9-a", "B9 Pizza", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        assertThat(JsonPath.<Integer>read(listByTerm("%"), "$.totalItems")).isZero();
        assertThat(JsonPath.<Integer>read(listByTerm("_"), "$.totalItems")).isZero();
    }

    @Test
    void listRejectsSizeAboveFiftyAndAnonymousOrNonAdminRequests() throws Exception {
        mockMvc.perform(get(ROUTE).param("size", "51").with(TestUsers.user(adminId)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(ROUTE)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ROUTE).with(TestUsers.user(UUID.randomUUID()))).andExpect(status().isForbidden());
    }

    @Test
    void editChangesOnlyTheSentFieldsAndAcceptsPostalCodeWithHyphen() throws Exception {
        UUID id = candidate("b9-editar", "B9 Editar", "Rua 1", null, null, PIZZA, PALMAS, "pending");

        perform(request(patch(ROUTE + "/{id}", id), """
                {"neighborhood": "Plano Diretor Norte", "postalCode": "77001-000", "cuisineId": 2}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.neighborhood").value("Plano Diretor Norte"))
                .andExpect(jsonPath("$.postalCode").value("77001000"))
                .andExpect(jsonPath("$.cuisine.id").value(2))
                .andExpect(jsonPath("$.name").value("B9 Editar"));
    }

    @Test
    void editCanChangeCityLatitudeAndLongitude() throws Exception {
        UUID id = candidate("b9-local", "B9 Local", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        perform(request(patch(ROUTE + "/{id}", id), """
                {"cityId": 3550308, "lat": -23.5, "lng": -46.6}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city.name").value("São Paulo"))
                .andExpect(jsonPath("$.lat").value(-23.5));
    }

    @Test
    void editRefusesGenericPostalCodeNonPendingAndUnknownReferences() throws Exception {
        UUID pendente = candidate("b9-cep", "B9 CEP", "Rua 1", "Centro", null, PIZZA, PALMAS, "pending");
        UUID aprovado = candidate("b9-aprovado", "B9 Aprovado", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "approved");

        perform(request(patch(ROUTE + "/{id}", pendente), """
                {"postalCode": "77000-000"}
                """)).andExpect(status().isBadRequest());
        perform(request(patch(ROUTE + "/{id}", pendente), """
                {"cuisineId": 999}
                """)).andExpect(status().is(422));
        perform(request(patch(ROUTE + "/{id}", pendente), """
                {"cityId": 9999999}
                """)).andExpect(status().is(422));
        perform(request(patch(ROUTE + "/{id}", aprovado), """
                {"neighborhood": "Centro"}
                """)).andExpect(status().is(409));
        perform(request(patch(ROUTE + "/{id}", UUID.randomUUID()), """
                {"neighborhood": "Centro"}
                """)).andExpect(status().isNotFound());
    }

    @Test
    void batchEditAppliesNeighborhoodAndCuisineAndReportsFailuresPerItem() throws Exception {
        UUID a = candidate("b9-lote-a", "B9 Lote A", "Rua 1", null, "77001000", PIZZA, PALMAS, "pending");
        UUID b = candidate("b9-lote-b", "B9 Lote B", "Rua 2", null, "77001000", PIZZA, PALMAS, "pending");
        UUID descartado = candidate("b9-lote-d", "B9 Lote D", "Rua 3", null, "77001000", PIZZA, PALMAS, "discarded");
        UUID inexistente = UUID.randomUUID();

        String result = body(perform(request(patch(ROUTE), """
                {"ids": ["%s", "%s", "%s", "%s", "%s"], "neighborhood": "Plano Diretor Sul", "cuisineId": 2}
                """.formatted(a, b, descartado, inexistente, a))).andExpect(status().isOk()));

        assertThat(JsonPath.<Integer>read(result, "$.done")).isEqualTo(2);
        assertThat(JsonPath.<List<String>>read(result, "$.failures[?(@.id == '" + descartado + "')].reason"))
                .containsExactly("invalid_status");
        assertThat(JsonPath.<List<String>>read(result, "$.failures[?(@.id == '" + inexistente + "')].reason"))
                .containsExactly("not_found");

        assertThat(jdbc.queryForObject("select neighborhood from restaurant_candidates where id = ?", String.class, a))
                .isEqualTo("Plano Diretor Sul");
        assertThat(jdbc.queryForObject("select cuisine_id from restaurant_candidates where id = ?", Short.class, b))
                .isEqualTo((short) 2);
    }

    @Test
    void batchEditRejectsEmptyListFiftyOneIdsNoFieldAndUnknownCuisine() throws Exception {
        UUID a = candidate("b9-regras", "B9 Regras", "Rua 1", null, "77001000", PIZZA, PALMAS, "pending");

        perform(request(patch(ROUTE), "{\"ids\": [], \"neighborhood\": \"Centro\"}")).andExpect(status().isBadRequest());
        perform(request(patch(ROUTE), batchBody(51, "\"neighborhood\": \"Centro\""))).andExpect(status().isBadRequest());
        perform(request(patch(ROUTE), "{\"ids\": [\"" + a + "\"]}")).andExpect(status().isBadRequest());
        perform(request(patch(ROUTE), "{\"ids\": [\"" + a + "\"], \"cuisineId\": 999}")).andExpect(status().is(422));
    }

    @Test
    void batchAcceptsFiftyIdsAndCountsRepeatedIdsOnce() throws Exception {
        UUID a = candidate("b9-repetido", "B9 Repetido", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        perform(request(patch(ROUTE), batchBody(50, "\"neighborhood\": \"Centro\""))).andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(0));
        perform(request(patch(ROUTE), "{\"ids\": [\"" + a + "\", \"" + a + "\"], \"neighborhood\": \"Centro\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1));
    }

    @Test
    void approveCreatesActiveRestaurantVisibleInSearchWhilePendingIsNot() throws Exception {
        UUID id = candidate("b9-aprova", "B9 Aprovada", "Rua 9", "Plano Diretor Sul", "77001000", PIZZA, PALMAS,
                "pending");
        assertThat(restaurantsSearch("B9 Aprovada")).isZero();

        perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1))
                .andExpect(jsonPath("$.failures").isEmpty());

        assertThat(jdbc.queryForObject("select status from restaurant_candidates where id = ?", String.class, id))
                .isEqualTo("approved");
        assertThat(restaurantsSearch("B9 Aprovada")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "select postal_code from restaurants where name = 'B9 Aprovada'", String.class)).isEqualTo("77001000");
    }

    @Test
    void approveReportsMissingFieldsInTheDocumentedNames() throws Exception {
        UUID id = candidate("b9-faltando", "B9 Faltando", null, null, null, PIZZA, PALMAS, "pending");

        String result = body(perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"))
                .andExpect(status().isOk()));

        assertThat(JsonPath.<Integer>read(result, "$.done")).isZero();
        assertThat(JsonPath.<String>read(result, "$.failures[0].reason")).isEqualTo("missing_data");
        assertThat(JsonPath.<List<String>>read(result, "$.failures[0].missingFields"))
                .containsExactly("address", "neighborhood", "postalCode");
    }

    @Test
    void approveDetectsSameNameAddressAndCityOfExistingRestaurantAsDuplicate() throws Exception {
        restaurant("B9 Igual", "Rua 1", "Centro", "77001000", PALMAS);
        UUID id = candidate("b9-igual", "B9 Igual", "RUA 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failures[0].reason").value("duplicate"));
    }

    @Test
    void approveSameNameOnlyWarnsAndIsAllowed() throws Exception {
        restaurant("B9 Mesmo Nome", "Rua 1", "Centro", "77001000", PALMAS);
        UUID id = candidate("b9-outro", "B9 Mesmo Nome", "Rua 2", "Centro", "77001000", PIZZA, PALMAS, "pending");

        perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1));
    }

    @Test
    void approveTwoEqualCandidatesInOneBatchCreatesOneRestaurant() throws Exception {
        UUID primeiro = candidate("b9-dup-1", "B9 Dup", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID segundo = candidate("b9-dup-2", "B9 Dup", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + primeiro + "\", \"" + segundo + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1))
                .andExpect(jsonPath("$.failures[0].reason").value("duplicate"));
        assertThat(jdbc.queryForObject("select count(*) from restaurants where name = 'B9 Dup'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void twoSimultaneousApprovalsWithReversedIdsAndEqualCandidatesCreateOneRestaurant() throws Exception {
        UUID primeiro = candidate("b9-par-1", "B9 Simultanea", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID segundo = candidate("b9-par-2", "B9 Simultanea", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        String ordem = "{\"ids\": [\"" + primeiro + "\", \"" + segundo + "\"]}";
        String inversa = "{\"ids\": [\"" + segundo + "\", \"" + primeiro + "\"]}";

        CompletableFuture<MvcResult> a = CompletableFuture.supplyAsync(
                () -> perform(request(post(ROUTE + "/approve"), ordem)).andReturn());
        CompletableFuture<MvcResult> b = CompletableFuture.supplyAsync(
                () -> perform(request(post(ROUTE + "/approve"), inversa)).andReturn());
        MvcResult resultA = a.get(15, TimeUnit.SECONDS);
        MvcResult resultB = b.get(15, TimeUnit.SECONDS);

        assertThat(resultA.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultB.getResponse().getStatus()).isEqualTo(200);
        int done = JsonPath.<Integer>read(body(resultA), "$.done") + JsonPath.<Integer>read(body(resultB), "$.done");
        assertThat(done).isEqualTo(1);
        List<String> reasons = new ArrayList<>();
        reasons.addAll(JsonPath.<List<String>>read(body(resultA), "$.failures[*].reason"));
        reasons.addAll(JsonPath.<List<String>>read(body(resultB), "$.failures[*].reason"));
        assertThat(reasons).doesNotContain("internal_error").hasSize(3);
        assertThat(jdbc.queryForObject("select count(*) from restaurants where name = 'B9 Simultanea'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void extraFieldsAreIgnoredAndSqlAndHtmlStayAsText() throws Exception {
        UUID id = candidate("b9-texto", "B9 Texto", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID fake = UUID.randomUUID();

        perform(request(patch(ROUTE + "/{id}", id), """
                {"neighborhood": "<i>Bairro</i>'; drop table restaurants; --", "status": "approved",
                 "restaurantId": "%s", "id": "%s"}
                """.formatted(fake, fake)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.restaurantId").doesNotExist());

        assertThat(jdbc.queryForObject("select neighborhood from restaurant_candidates where id = ?", String.class, id))
                .isEqualTo("<i>Bairro</i>'; drop table restaurants; --");
        assertThat(jdbc.queryForObject("select restaurant_id from restaurant_candidates where id = ?", UUID.class, id))
                .isNull();
        assertThat(jdbc.queryForObject("select count(*) from restaurant_candidates where id = ?", Integer.class, fake))
                .isZero();
    }

    @Test
    void neighborhoodWithTrailingNewlineIsRefusedTheSameWayInBatchAndSingleEdit() throws Exception {
        UUID id = candidate("b9-quebra", "B9 Quebra", "Rua 1", null, "77001000", PIZZA, PALMAS, "pending");

        perform(request(patch(ROUTE + "/{id}", id), "{\"neighborhood\": \"Centro\\n\"}"))
                .andExpect(status().isBadRequest());
        perform(request(patch(ROUTE), "{\"ids\": [\"" + id + "\"], \"neighborhood\": \"Centro\\n\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void approveFiftyOneIdsIsRefused() throws Exception {
        perform(request(post(ROUTE + "/approve"), batchBody(51, null))).andExpect(status().isBadRequest());
    }

    @Test
    void middleItemFailingInTheDatabaseIsUndoneAndTheOthersAreWritten() throws Exception {
        UUID primeiro = candidate("b9-ok-1", "B9 Primeiro", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID meio = candidate("b9-falha", "B9 FALHA", "Rua 2", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID ultimo = candidate("b9-ok-3", "B9 Ultimo", "Rua 3", "Centro", "77001000", PIZZA, PALMAS, "pending");
        jdbc.execute("""
                create function public.b9_falha() returns trigger language plpgsql as $$
                begin
                  if new.name = 'B9 FALHA' then raise exception 'falha provocada'; end if;
                  return new;
                end $$
                """);
        jdbc.execute("create trigger b9_falha before insert on public.restaurants "
                + "for each row execute function public.b9_falha()");

        perform(request(post(ROUTE + "/approve"),
                "{\"ids\": [\"" + primeiro + "\", \"" + meio + "\", \"" + ultimo + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(2))
                .andExpect(jsonPath("$.failures[0].id").value(meio.toString()))
                .andExpect(jsonPath("$.failures[0].reason").value("internal_error"))
                .andExpect(jsonPath("$.failures[0].detail").doesNotExist());

        assertThat(jdbc.queryForObject("select status from restaurant_candidates where id = ?", String.class, meio))
                .isEqualTo("pending");
        assertThat(jdbc.queryForObject("select status from restaurant_candidates where id = ?", String.class, primeiro))
                .isEqualTo("approved");
        assertThat(jdbc.queryForObject("select status from restaurant_candidates where id = ?", String.class, ultimo))
                .isEqualTo("approved");
    }

    @Test
    void approveWaitingOnAnotherTransactionThatDiscardsTheCandidateReportsInvalidStatus() throws Exception {
        UUID id = candidate("b9-lock", "B9 Lock", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        MvcResult result = whileAnotherTransactionHolds(
                "update restaurant_candidates set status = 'discarded' where id = '" + id + "'",
                request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"));

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(JsonPath.<String>read(body(result), "$.failures[0].reason")).isEqualTo("invalid_status");
    }

    @Test
    void approveWhileAnotherUncommittedRestaurantIsInsertedReportsDuplicate() throws Exception {
        UUID id = candidate("b9-corrida", "B9 Corrida", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");

        MvcResult result = whileAnotherTransactionHolds(
                "insert into restaurants (name, address, neighborhood, postal_code, city_id, lat, lng, cuisine_id) "
                        + "values ('B9 Corrida', 'Rua 1', 'Centro', '77001000', 1721000, -10, -48, 1)",
                request(post(ROUTE + "/approve"), "{\"ids\": [\"" + id + "\"]}"));

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(JsonPath.<String>read(body(result), "$.failures[0].reason")).isEqualTo("duplicate");
    }

    @Test
    void discardOnlyPendingAndRestoreOnlyDiscarded() throws Exception {
        UUID pendente = candidate("b9-desc", "B9 Desc", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID aprovado = candidate("b9-app", "B9 App", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        UUID inexistente = UUID.randomUUID();

        perform(request(post(ROUTE + "/discard"), "{\"ids\": [\"" + pendente + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1));
        perform(request(post(ROUTE + "/restore"), "{\"ids\": [\"" + pendente + "\", \"" + aprovado + "\", \""
                + inexistente + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(1))
                .andExpect(jsonPath("$.failures.length()").value(2));
        assertThat(jdbc.queryForObject("select status from restaurant_candidates where id = ?", String.class, pendente))
                .isEqualTo("pending");
    }

    @Test
    void discardFailsForApprovedCandidate() throws Exception {
        UUID aprovado = candidate("b9-fixo", "B9 Fixo", "Rua 1", "Centro", "77001000", PIZZA, PALMAS, "pending");
        perform(request(post(ROUTE + "/approve"), "{\"ids\": [\"" + aprovado + "\"]}")).andExpect(status().isOk());

        perform(request(post(ROUTE + "/discard"), "{\"ids\": [\"" + aprovado + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failures[0].reason").value("invalid_status"));
    }

    @Test
    void batchRoutesRequireAdminAndAToken() throws Exception {
        String body = "{\"ids\": [\"" + UUID.randomUUID() + "\"]}";
        mockMvc.perform(post(ROUTE + "/approve").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch(ROUTE).with(TestUsers.user(UUID.randomUUID())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\": [\"" + UUID.randomUUID() + "\"], \"neighborhood\": \"Centro\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void nullIdInTheBatchIsRefusedAsBadRequest() throws Exception {
        perform(request(post(ROUTE + "/discard"), "{\"ids\": [null]}")).andExpect(status().isBadRequest());
    }

    @Test
    void batchActionsAboveLimitReturn429() throws Exception {
        for (int i = 0; i < 30; i++) {
            perform(request(post(ROUTE + "/discard"), "{\"ids\": [\"" + UUID.randomUUID() + "\"]}"))
                    .andExpect(status().isOk());
        }
        perform(request(post(ROUTE + "/discard"), "{\"ids\": [\"" + UUID.randomUUID() + "\"]}"))
                .andExpect(status().isTooManyRequests());
    }

    private List<String> sourceIds(String query) throws Exception {
        return JsonPath.read(list(query), "$.items[*].sourceId");
    }

    private String list(String query) throws Exception {
        return body(perform(request(get(ROUTE + query))));
    }

    private String listByTerm(String term) throws Exception {
        return body(perform(request(get(ROUTE).param("q", term))));
    }

    private int restaurantsSearch(String term) throws Exception {
        return JsonPath.read(body(mockMvc.perform(get("/api/restaurants").param("q", term)
                .with(TestUsers.user(UUID.randomUUID()))).andReturn()), "$.totalItems");
    }

    private UUID candidate(String sourceId, String name, String address, String neighborhood, String postal,
            int cuisineId, int cityId, String status) {
        UUID restaurantId = "approved".equals(status)
                ? jdbc.queryForObject("""
                        insert into restaurants (name, address, neighborhood, postal_code, city_id, lat, lng, cuisine_id)
                        values (?, ?, 'Centro', '77001000', ?, -10, -48, 1)
                        returning id
                        """, UUID.class, name + " restaurante", "Rua aprovada " + sourceId, cityId)
                : null;
        return jdbc.queryForObject("""
                insert into restaurant_candidates (source, source_id, name, address, neighborhood, postal_code,
                    city_id, cuisine_id, lat, lng, confidence, status, restaurant_id)
                values ('overture', ?, ?, ?, ?, ?, ?, ?, -10, -48, 0.9, ?, ?)
                returning id
                """, UUID.class, sourceId, name, address, neighborhood, postal, cityId, cuisineId, status, restaurantId);
    }

    private void restaurant(String name, String address, String neighborhood, String postal, int cityId) {
        jdbc.update("""
                insert into restaurants (name, address, neighborhood, postal_code, city_id, lat, lng, cuisine_id)
                values (?, ?, ?, ?, ?, -10, -48, 1)
                """, name, address, neighborhood, postal, cityId);
    }

    private MvcResult whileAnotherTransactionHolds(String sql, MockHttpServletRequestBuilder request)
            throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate(sql);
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
        throw new AssertionError("A ação concorrente não chegou a esperar");
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) {
        try {
            return mockMvc.perform(request);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private MockHttpServletRequestBuilder request(MockHttpServletRequestBuilder builder) {
        return builder.with(TestUsers.user(adminId));
    }

    private MockHttpServletRequestBuilder request(MockHttpServletRequestBuilder builder, String body) {
        return builder.with(TestUsers.user(adminId)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String body(MvcResult result) {
        return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private static String body(ResultActions result) throws Exception {
        return body(result.andReturn());
    }


    private static String batchBody(int size, String extra) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ids.add("\"" + UUID.randomUUID() + "\"");
        }
        String base = "\"ids\": [" + String.join(",", ids) + "]";
        return "{" + base + (extra == null ? "" : ", " + extra) + "}";
    }

}
