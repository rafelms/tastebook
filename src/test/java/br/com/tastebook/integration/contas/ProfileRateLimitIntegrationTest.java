package br.com.tastebook.integration.contas;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.support.IntegrationTest;
import java.util.UUID;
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
class ProfileRateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void profileWritesAboveLimitReturn429() throws Exception {
        UUID userId = newProfile("limite");

        for (long i = 0; i < RateLimitPolicy.PROFILE_WRITE.getCapacity(); i++) {
            patchDisplayName(userId).andExpect(status().isOk());
        }

        patchDisplayName(userId)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    private ResultActions patchDisplayName(UUID userId) throws Exception {
        return mockMvc.perform(patch("/api/me")
                .with(jwt().jwt(token -> token.subject(userId.toString())))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"displayName": "Novo Nome"}
                        """));
    }

    private UUID newProfile(String username) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        jdbc.update("insert into profiles (id, username, display_name) values (?, ?, ?)", id, username, username);
        return id;
    }

}
