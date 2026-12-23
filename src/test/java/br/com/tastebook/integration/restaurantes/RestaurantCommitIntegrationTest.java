package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.RestaurantBodies.restaurant;
import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
@AutoConfigureMockMvc
class RestaurantCommitIntegrationTest {

    private static final String ROUTE = "/api/admin/restaurants";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    private UUID adminId;

    @BeforeEach
    void createAdmin() {
        adminId = TestUsers.newAdmin(jdbc, "corrida");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from restaurants");
        jdbc.update("delete from auth.users where id = ?", adminId);
    }

    @Test
    void concurrentDuplicateOnCreateReturns409() throws Exception {
        MvcResult result = whileAnotherInsertIsPending("Corrida", request(post(ROUTE), restaurant("Corrida", "Rua 1")));

        assertDuplicate(result);
    }

    @Test
    void concurrentDuplicateOnUpdateReturns409() throws Exception {
        String id = JsonPath.read(perform(request(post(ROUTE), restaurant("Antigo", "Rua 1")))
                .getResponse().getContentAsString(), "$.id");

        MvcResult result = whileAnotherInsertIsPending("Novo", request(patch(ROUTE + "/{id}", id), """
                {"name": "Novo"}
                """));

        assertDuplicate(result);
    }

    private void assertDuplicate(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(JsonPath.<String>read(body, "$.detail"))
                .isEqualTo("Já existe um restaurante com esse nome e endereço nesta cidade");
    }

    @Test
    void updateMovesUpdatedAtAndKeepsCreatedAt() throws Exception {
        String created = perform(request(post(ROUTE), restaurant("Datas", "Rua 1")))
                .getResponse().getContentAsString();

        String updated = perform(request(patch(ROUTE + "/{id}", JsonPath.<String>read(created, "$.id")), """
                {"neighborhood": "Centro"}
                """)).getResponse().getContentAsString();

        assertThat(instant(updated, "$.updatedAt")).isAfter(instant(created, "$.updatedAt"));
        assertThat(instant(updated, "$.createdAt")).isEqualTo(instant(created, "$.createdAt"));
    }

    private MvcResult whileAnotherInsertIsPending(String name, MockHttpServletRequestBuilder request)
            throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    insert into restaurants (name, address, neighborhood, city_id, lat, lng, cuisine_id)
                    values ('%s', 'Rua 1', 'Centro', 1721000, -10, -48, 1)
                    """.formatted(name));
            CompletableFuture<MvcResult> response = CompletableFuture.supplyAsync(() -> perform(request));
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
        return builder.with(user(adminId)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MvcResult perform(MockHttpServletRequestBuilder request) {
        try {
            return mockMvc.perform(request).andReturn();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Instant instant(String json, String path) {
        return Instant.parse(JsonPath.<String>read(json, path));
    }

}
