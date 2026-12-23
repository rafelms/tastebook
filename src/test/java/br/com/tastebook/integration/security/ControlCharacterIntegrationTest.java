package br.com.tastebook.integration.security;

import static br.com.tastebook.support.TestUsers.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.RestaurantBodies;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import java.util.List;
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
class ControlCharacterIntegrationTest {

    private static final List<String> FORBIDDEN_IN_JSON =
            List.of("\\tSushi", "Sushi\\n", "Sushi\\u0000", "Su\\u202eshi", "\\u2066Sushi",
                    "Su\\u2028shi", "Sushi\\u2029", "Su\\u206ashi", "Sushi\\u206f", "Su\\ud800shi");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID adminId;
    private UUID restaurantId;

    @BeforeEach
    void createAdminAndRestaurant() {
        adminId = TestUsers.newAdmin(jdbc, "controle");
        restaurantId = TestRestaurants.newRestaurant(jdbc, "Base");
    }

    @Test
    void restaurantTextsRejectControlAndBidirectionalCharacters() throws Exception {
        for (String text : FORBIDDEN_IN_JSON) {
            expectError(body(post("/api/admin/restaurants"), RestaurantBodies.restaurant(text, "Rua 1")), "name");
            expectError(body(post("/api/admin/restaurants"), RestaurantBodies.restaurant("Nome", text)), "address");
            expectError(body(patch("/api/admin/restaurants/{id}", restaurantId),
                    "{\"neighborhood\": \"" + text + "\"}"), "neighborhood");
        }
    }

    @Test
    void profileTextsRejectControlAndBidirectionalCharacters() throws Exception {
        for (String text : FORBIDDEN_IN_JSON) {
            expectError(body(patch("/api/me"), "{\"displayName\": \"" + text + "\"}"), "displayName");
        }
        UUID userId = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", userId);
        mockMvc.perform(body(post("/api/me"), "{\"username\": \"\\tana\", \"displayName\": \"Ana\"}")
                        .with(user(userId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists());
    }

    @Test
    void visitTextsRejectControlAndBidirectionalCharacters() throws Exception {
        for (String text : FORBIDDEN_IN_JSON) {
            expectError(body(post("/api/visits"), visit("Bom", text)), "['dishes[0].name']");
        }
        for (String comment : List.of("a\\tb", "a\\rb", "a\\u0001", "\\u0001", "a\\u202eb",
                "a\\u2028b", "\\u2029", "a\\u206ab", "a\\udc00b")) {
            expectError(body(post("/api/visits"), visit(comment, "Temaki")), "comment");
        }
    }

    @Test
    void commentKeepsLineBreaksAsLf() throws Exception {
        mockMvc.perform(body(post("/api/visits"), visit("um\\r\\ndois\\ntres", "Temaki")).with(user(adminId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment").value("um\ndois\ntres"));
    }

    @Test
    void joinedEmojiAndDirectionMarksAreAccepted() throws Exception {
        String text = "Familia \\ud83d\\udc68\\u200d\\ud83d\\udc69 \\u200e\\u200f\\u061c";

        mockMvc.perform(body(post("/api/visits"), visit(text, text)).with(user(adminId)))
                .andExpect(status().isCreated());
        mockMvc.perform(body(patch("/api/me"), "{\"displayName\": \"" + text + "\"}").with(user(adminId)))
                .andExpect(status().isOk());
    }

    @Test
    void theThreeSearchesRejectControlAndBidirectionalCharacters() throws Exception {
        for (String term : List.of("\tsushi", "sushi\n", "su\u0000shi", "sushi\u202E", "\u2066sushi",
                "su\u2028shi", "sushi\u2029", "su\u206Ashi", "sushi\u206F")) {
            for (String route : List.of("/api/cities", "/api/restaurants", "/api/admin/restaurants")) {
                expectError(get(route).param("q", term), "['search.q']");
            }
        }
    }

    private String visit(String comment, String dish) {
        return "{\"restaurantId\": \"%s\", \"stars\": 4, \"comment\": \"%s\", \"dishes\": [{\"name\": \"%s\"}]}"
                .formatted(restaurantId, comment, dish);
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }

    private ResultActions expectError(MockHttpServletRequestBuilder request, String field) throws Exception {
        String path = field.startsWith("[") ? "$.errors" + field : "$.errors." + field;
        return mockMvc.perform(request.with(user(adminId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(path).exists());
    }

}
