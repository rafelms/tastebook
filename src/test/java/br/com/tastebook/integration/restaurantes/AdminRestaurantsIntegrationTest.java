package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.RestaurantBodies.restaurant;
import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class AdminRestaurantsIntegrationTest {

    private static final String ROUTE = "/api/admin/restaurants";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private UUID adminId;

    @BeforeEach
    void createAdmin() {
        adminId = TestUsers.newAdmin(jdbc, "equipe");
    }

    @Test
    void createReturns201WithLocationAndTheRestaurant() throws Exception {
        ResultActions result = create(restaurant("  Sushi do Lago ", " Quadra 104 Sul "));

        String id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        result.andExpect(status().isCreated())
                .andExpect(header().string("Location", ROUTE + "/" + id))
                .andExpect(jsonPath("$.name").value("Sushi do Lago"))
                .andExpect(jsonPath("$.address").value("Quadra 104 Sul"))
                .andExpect(jsonPath("$.neighborhood").value("Plano Diretor Sul"))
                .andExpect(jsonPath("$.city.name").value("Palmas"))
                .andExpect(jsonPath("$.city.state").value("TO"))
                .andExpect(jsonPath("$.cuisine.slug").value("japonesa"))
                .andExpect(jsonPath("$.lat").value(-10.184))
                .andExpect(jsonPath("$.lng").value(-48.333))
                .andExpect(jsonPath("$.status").value("active"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void createWithInvalidFieldsReturns400WithFieldErrors() throws Exception {
        create("""
                {"name": "   ", "address": "%s", "neighborhood": "%s",
                 "cityId": 123, "cuisineId": 40000, "lat": 91, "lng": -181}
                """.formatted("a".repeat(201), "b".repeat(81)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.neighborhood").exists())
                .andExpect(jsonPath("$.errors.cityId").exists())
                .andExpect(jsonPath("$.errors.cuisineId").exists())
                .andExpect(jsonPath("$.errors.lat").exists())
                .andExpect(jsonPath("$.errors.lng").exists());
        create("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.cityId").exists())
                .andExpect(jsonPath("$.errors.lat").exists());
    }

    @Test
    void patchWithBlankTextOrUnknownStatusReturns400() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        update(id, """
                {"name": "   ", "address": " ", "neighborhood": ""}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.neighborhood").exists());
        update(id, """
                {"status": "removed"}
                """).andExpect(status().isBadRequest());
    }

    @Test
    void listWithInvalidParametersReturns400() throws Exception {
        list("?status=ACTIVE").andExpect(status().isBadRequest());
        list("?size=51").andExpect(status().isBadRequest());
        list("?page=-1").andExpect(status().isBadRequest());
        list("?q=" + "x".repeat(121)).andExpect(status().isBadRequest());
    }

    @Test
    void routesWithoutTokenReturn401() throws Exception {
        mockMvc.perform(get(ROUTE)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(ROUTE).contentType(MediaType.APPLICATION_JSON).content(restaurant("A", "B")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch(ROUTE + "/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void routesWithoutAdminRoleReturn403() throws Exception {
        UUID commonId = TestUsers.newProfile(jdbc, "comum");

        mockMvc.perform(get(ROUTE).with(user(commonId))).andExpect(status().isForbidden());
        mockMvc.perform(post(ROUTE).with(user(commonId))
                        .contentType(MediaType.APPLICATION_JSON).content(restaurant("A", "B")))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch(ROUTE + "/{id}", UUID.randomUUID()).with(user(commonId))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from restaurants", Integer.class)).isZero();
    }

    @Test
    void userWithoutAdminRoleReceives403BeforeAnyValidation() throws Exception {
        RequestPostProcessor common = user(TestUsers.newProfile(jdbc, "curioso"));

        expectForbidden(post(ROUTE).contentType(MediaType.APPLICATION_JSON).content("{}").with(common));
        expectForbidden(post(ROUTE).contentType(MediaType.APPLICATION_JSON).content("{").with(common));
        expectForbidden(patch(ROUTE + "/abc").contentType(MediaType.APPLICATION_JSON).content("{}").with(common));
        expectForbidden(get(ROUTE).param("status", "removed").with(common));
    }

    @Test
    void numberInsteadOfStatusReturns400AndKeepsTheRestaurantVisible() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        update(id, """
                {"status": 1}
                """).andExpect(status().isBadRequest());
        update(id, """
                {"status": "1"}
                """).andExpect(status().isBadRequest());

        list("").andExpect(jsonPath("$.items[0].status").value("active"));
    }

    @Test
    void patchOfTheNameDoesNotRewriteTheStatus() throws Exception {
        String id = createdId("Sushi", "Rua 1");
        jdbc.execute("""
                create function public.recusa_status() returns trigger language plpgsql
                as $$ begin raise exception 'status regravado'; end $$
                """);
        jdbc.execute("""
                create trigger restaurants_recusa_status before update of status on restaurants
                for each row execute function public.recusa_status()
                """);

        update(id, """
                {"name": "Outro Nome"}
                """).andExpect(status().isOk());
    }

    @Test
    void patchOfUnknownRestaurantReturns404() throws Exception {
        update(UUID.randomUUID().toString(), "{}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Restaurante não encontrado"));
    }

    @Test
    void sameNameAddressAndCityIgnoringCaseAccentAndSpacesReturns409() throws Exception {
        createdId("Lámen São João", "Rua das Flores, 1");

        create(restaurant("lamen   sao joao", "RUA DAS FLORES, 1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Já existe um restaurante com esse nome e endereço nesta cidade"));
    }

    @Test
    void patchThatBecomesADuplicateReturns409() throws Exception {
        createdId("Sushi", "Rua 1");
        String other = createdId("Pizza", "Rua 1");

        update(other, """
                {"name": "SUSHI"}
                """).andExpect(status().isConflict());
    }

    @Test
    void patchThatKeepsNameAddressAndCityDoesNotConflictWithItself() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        update(id, """
                {"name": "SUSHI", "neighborhood": "Centro"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("SUSHI"))
                .andExpect(jsonPath("$.neighborhood").value("Centro"))
                .andExpect(jsonPath("$.address").value("Rua 1"));
    }

    @Test
    void unknownCityOrCuisineReturns422() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        create(restaurant("A", "B").replace("1721000", "9999999"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Cidade não encontrada"));
        create(restaurant("A", "B").replace("\"cuisineId\": 1", "\"cuisineId\": 999"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Tipo de comida não encontrado"));
        update(id, """
                {"cityId": 9999999}
                """).andExpect(status().is(422));
        update(id, """
                {"cuisineId": 999}
                """).andExpect(status().is(422));
    }

    @Test
    void patchChangesCityCuisineAndCoordinates() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        update(id, """
                {"cityId": 3550308, "cuisineId": 2, "lat": -23.5, "lng": -46.6}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city.name").value("São Paulo"))
                .andExpect(jsonPath("$.cuisine.slug").value("italiana"))
                .andExpect(jsonPath("$.lat").value(-23.5))
                .andExpect(jsonPath("$.lng").value(-46.6));
    }

    @Test
    void newFoodTypesCanBeUsedOnCreateAndPatch() throws Exception {
        create(restaurant("Burger", "Rua 9").replace("\"cuisineId\": 1", "\"cuisineId\": 9"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cuisine.slug").value("hamburguer"));
        String id = createdId("Dog", "Rua 8");

        update(id, """
                {"cuisineId": 17}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuisine.name").value("Outros"));
    }

    @Test
    void hiddenRestaurantStaysInTheTeamListAndCanBeReactivated() throws Exception {
        String id = createdId("Sushi", "Rua 1");

        update(id, """
                {"status": "hidden"}
                """).andExpect(jsonPath("$.status").value("hidden"));
        list("").andExpect(jsonPath("$.items[0].status").value("hidden"));
        list("?status=hidden").andExpect(jsonPath("$.totalItems").value(1));
        list("?status=active").andExpect(jsonPath("$.totalItems").value(0));

        update(id, """
                {"status": "active"}
                """).andExpect(jsonPath("$.status").value("active"));
        list("?status=active").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void listSearchesNameAndNeighborhoodInAlphabeticalOrder() throws Exception {
        createdId("Zebu", "Rua 1");
        createdId("Árvore", "Rua 2");
        create(restaurant("Bistrô", "Rua 3").replace("Plano Diretor Sul", "Jardim Aureny"));

        list("")
                .andExpect(jsonPath("$.items[0].name").value("Árvore"))
                .andExpect(jsonPath("$.items[1].name").value("Bistrô"))
                .andExpect(jsonPath("$.items[2].name").value("Zebu"));
        list("?q=ARVORE").andExpect(jsonPath("$.totalItems").value(1));
        list("?q=aureny").andExpect(jsonPath("$.items[0].name").value("Bistrô"));
        list("?q=%25").andExpect(jsonPath("$.totalItems").value(0));
        list("?page=1&size=2")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listDoesNotQueryOncePerItem() throws Exception {
        createdId("A", "Rua 1");
        long withOne = statementsToList();

        create(restaurant("B", "Rua 2").replace("1721000", "3550308").replace("\"cuisineId\": 1", "\"cuisineId\": 2"))
                .andExpect(status().isCreated());
        create(restaurant("C", "Rua 3").replace("1721000", "4117602").replace("\"cuisineId\": 1", "\"cuisineId\": 3"))
                .andExpect(status().isCreated());

        assertThat(statementsToList()).isEqualTo(withOne);
    }

    private void expectForbidden(RequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {"status": 403, "title": "Acesso negado",
                         "detail": "Você não tem permissão para esta ação"}
                        """, JsonCompareMode.STRICT));
    }

    private long statementsToList() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        list("").andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private ResultActions create(String body) throws Exception {
        return mockMvc.perform(post(ROUTE).with(user(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String createdId(String name, String address) throws Exception {
        String response = create(restaurant(name, address))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions update(String id, String body) throws Exception {
        return mockMvc.perform(patch(ROUTE + "/{id}", id).with(user(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions list(String queryString) throws Exception {
        return mockMvc.perform(get(java.net.URI.create(ROUTE + queryString)).with(user(adminId)));
    }

}
