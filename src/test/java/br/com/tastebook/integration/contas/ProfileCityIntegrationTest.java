package br.com.tastebook.integration.contas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class ProfileCityIntegrationTest {

    private static final int PALMAS = 1721000;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void enableStatistics() {
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
    }

    @AfterEach
    void disableStatistics() {
        statistics.setStatisticsEnabled(false);
    }

    @Test
    void myProfileReturnsTheCityWithOneExtraQuery() throws Exception {
        UUID userId = newProfile("palmas", PALMAS);

        expectPalmas(mockMvc.perform(get("/api/me").with(user(userId))));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    void myProfileWithoutCityDoesNotQueryCities() throws Exception {
        UUID userId = newProfile("semcidade", null);

        mockMvc.perform(get("/api/me").with(user(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").doesNotExist());

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(3);
    }

    @Test
    void publicProfileReturnsTheCity() throws Exception {
        newProfile("publico", PALMAS);

        expectPalmas(mockMvc.perform(get("/api/profiles/{username}", "publico").with(user(UUID.randomUUID()))));
    }

    @Test
    void patchWithoutCityKeepsTheCurrentOne() throws Exception {
        UUID userId = newProfile("mantem", PALMAS);

        expectPalmas(patchProfile(userId, """
                {"displayName": "Outro Nome"}
                """));
    }

    @Test
    void patchWithUnknownCityReturns422() throws Exception {
        UUID userId = newProfile("invalida", PALMAS);

        patchProfile(userId, """
                {"cityId": 9999999}
                """)
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Cidade não encontrada"));
    }

    private void expectPalmas(ResultActions result) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.city.id").value(PALMAS))
                .andExpect(jsonPath("$.city.name").value("Palmas"))
                .andExpect(jsonPath("$.city.state").value("TO"));
    }

    private ResultActions patchProfile(UUID userId, String body) throws Exception {
        return mockMvc.perform(patch("/api/me").with(user(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private UUID newProfile(String username, Integer cityId) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        jdbc.update("insert into profiles (id, username, display_name, city_id) values (?, ?, ?, ?)",
                id, username, username, cityId);
        return id;
    }

    private RequestPostProcessor user(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()));
    }

}
