package br.com.tastebook.integration.security;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestRestaurants;
import br.com.tastebook.support.TestUsers;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PersonalDataLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    private UUID firstUser;
    private UUID secondUser;

    @BeforeEach
    void createUsers() {
        firstUser = UUID.randomUUID();
        secondUser = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", firstUser);
        jdbc.update("insert into auth.users (id) values (?)", secondUser);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from auth.users where id in (?, ?)", firstUser, secondUser);
    }

    @Test
    void usernameRaceLogsOnlyTheConstraint(CapturedOutput output) throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("insert into profiles (id, username, display_name) values ('%s', '%s', 'x')"
                    .formatted(firstUser, "segredo.usuario"));
            CompletableFuture<Integer> response = CompletableFuture.supplyAsync(() -> send("/api/me", secondUser,
                    "{\"username\": \"segredo.usuario\", \"displayName\": \"Segredo Nome\"}")
                    .getStatus());
            awaitBlockedWrite();
            connection.commit();
            connection.setAutoCommit(true);

            assertThat(response.get(10, TimeUnit.SECONDS)).isEqualTo(409);
        }
        assertThat(output.getAll())
                .contains("sqlState=23505", "constraint=profiles_username")
                .doesNotContain("segredo.usuario", "Segredo Nome");
    }

    @Test
    void invalidJsonValueIsNotLogged(CapturedOutput output) {
        for (String body : new String[] {
                "{\"username\": \"ana\", \"displayName\": \"Ana\", \"avatarColor\": \"segredo-enviado\"}",
                "{\"displayName\": segredo-enviado}"}) {
            assertThat(send("/api/me", firstUser, body).getStatus()).isEqualTo(400);
        }

        assertThat(output.getAll())
                .contains("Requisição recusada pelo Spring MVC: status=400")
                .doesNotContain("segredo-enviado");
    }

    @Test
    void oversizedListProducesASmallLog(CapturedOutput output) {
        UUID author = TestUsers.newProfile(jdbc, "lista.gigante");
        UUID restaurantId = TestRestaurants.newRestaurant(jdbc, "Lista");
        try {
            int before = output.getAll().length();

            assertThat(send("/api/visits", author, "{\"restaurantId\": \"%s\", \"stars\": 4, \"dishes\": [%s]}"
                    .formatted(restaurantId, String.join(",", Collections.nCopies(5000, "{}")))).getStatus())
                    .isEqualTo(400);
            assertThat(output.getAll().length() - before).isLessThan(1000);
        } finally {
            jdbc.update("delete from restaurants where id = ?", restaurantId);
            jdbc.update("delete from auth.users where id = ?", author);
        }
    }

    private MockHttpServletResponse send(String route, UUID userId, String body) {
        try {
            return mockMvc.perform(post(route).with(user(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn().getResponse();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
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
        throw new AssertionError("A escrita concorrente não chegou a esperar");
    }

}
