package br.com.tastebook.integration.security;

import static br.com.tastebook.support.TestUsers.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.RestaurantBodies;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class InvalidTextIntegrationTest {

    private static final String NUL = "a\\u0000b";
    private static final String INVISIBLE = "\\u00a0\\u200b";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID adminId;

    @BeforeEach
    void createAdmin() {
        adminId = TestUsers.newAdmin(jdbc, "texto");
    }

    @Test
    void nulInCitySearchReturns400() throws Exception {
        expectBadRequest(get("/api/cities").param("q", "pa\u0000"));
    }

    @Test
    void nulInTeamSearchReturns400() throws Exception {
        expectBadRequest(get("/api/admin/restaurants").param("q", "pa\u0000"));
    }

    @Test
    void nulInPublicProfilePathReturns400() throws Exception {
        mockMvc.perform(get("/api/profiles/{username}", "a\u0000b").with(user(adminId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nulInProfileNameReturns400() throws Exception {
        expectBadRequest(body(patch("/api/me"), "{\"displayName\": \"" + NUL + "\"}"));
    }

    @Test
    void nulInNewRestaurantReturns400() throws Exception {
        expectBadRequest(body(post("/api/admin/restaurants"), RestaurantBodies.restaurant(NUL, "Rua 1")));
    }

    @Test
    void nulInRestaurantUpdateReturns400() throws Exception {
        String created = mockMvc.perform(body(post("/api/admin/restaurants"),
                        RestaurantBodies.restaurant("Sushi", "Rua 1")).with(user(adminId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        expectBadRequest(body(patch("/api/admin/restaurants/{id}", JsonPath.<String>read(created, "$.id")),
                "{\"neighborhood\": \"" + NUL + "\"}"));
    }

    @Test
    void storedInvisibleNameMakesUnrelatedUpdateReturn400() throws Exception {
        jdbc.update("update profiles set display_name = ? where id = ?", "\u200B", adminId);

        expectBadRequest(body(patch("/api/me"), "{\"avatarColor\": 3}"));
    }

    @Test
    void nulInNewProfileReturns400() throws Exception {
        UUID userId = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", userId);

        mockMvc.perform(post("/api/me").with(user(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"nulo\", \"displayName\": \"" + NUL + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invisibleProfileNameReturns400OnCreateAndUpdate() throws Exception {
        UUID userId = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", userId);

        mockMvc.perform(post("/api/me").with(user(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"vazio\", \"displayName\": \"" + INVISIBLE + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.displayName").exists());
        expectBadRequest(body(patch("/api/me"), "{\"displayName\": \"" + INVISIBLE + "\"}"))
                .andExpect(jsonPath("$.errors.displayName").exists());
    }

    @Test
    void invisibleRestaurantTextsReturn400OnCreateAndUpdate() throws Exception {
        String invisible = """
                {"name": "%1$s", "address": "%1$s", "neighborhood": "%1$s",
                 "postalCode": "77001000", "cityId": 1721000, "cuisineId": 1, "lat": -10, "lng": -48}
                """.formatted(INVISIBLE);

        expectBadRequest(body(post("/api/admin/restaurants"), invisible))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.neighborhood").exists());
        expectBadRequest(body(patch("/api/admin/restaurants/{id}", UUID.randomUUID()), invisible))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.neighborhood").exists());
    }

    @Test
    void accentsEmojiAndInvisibleCharactersInTheMiddleAreAccepted() throws Exception {
        mockMvc.perform(body(post("/api/admin/restaurants"),
                        RestaurantBodies.restaurant("Açaí\\u00a0do\\u200b Zé \uD83C\uDF63", "Rua 1"))
                        .with(user(adminId)))
                .andExpect(status().isCreated());
        mockMvc.perform(body(patch("/api/me"), "{\"displayName\": \"\u2764\uFE0F\"}").with(user(adminId)))
                .andExpect(status().isOk());
    }

    @Test
    void fullWidthWildcardsAreTreatedAsTextInBothSearches() throws Exception {
        mockMvc.perform(body(post("/api/admin/restaurants"), RestaurantBodies.restaurant("Sushi", "Rua 1"))
                        .with(user(adminId)))
                .andExpect(status().isCreated());

        for (String term : new String[] {"\uFF05\uFF05", "\uFF3F\uFF3F", "\uFE6A\uFE6A"}) {
            mockMvc.perform(get("/api/cities").param("q", term).with(user(adminId)))
                    .andExpect(jsonPath("$.totalItems").value(0));
            mockMvc.perform(get("/api/admin/restaurants").param("q", term).with(user(adminId)))
                    .andExpect(jsonPath("$.totalItems").value(0));
        }
    }

    private ResultActions expectBadRequest(
            MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(user(adminId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }

}
