package br.com.tastebook.integration.contas;

import static br.com.tastebook.support.TestUsers.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class ProfileAdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void myProfileOfTeamMemberHasAdminTrueOnReadAndUpdate() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "equipe");

        mockMvc.perform(get("/api/me").with(user(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admin").value(true));
        mockMvc.perform(patch("/api/me").with(user(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.admin").value(true));
    }

    @Test
    void newProfileHasAdminFalse() throws Exception {
        UUID userId = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", userId);

        mockMvc.perform(post("/api/me").with(user(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "nova", "displayName": "Nova"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admin").value(false));
        mockMvc.perform(get("/api/me").with(user(userId)))
                .andExpect(jsonPath("$.admin").value(false));
    }

    @Test
    void publicProfileDoesNotExposeTheRole() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "chefe");

        mockMvc.perform(get("/api/profiles/{username}", "chefe").with(user(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("chefe"))
                .andExpect(jsonPath("$.admin").doesNotExist());
    }

}
