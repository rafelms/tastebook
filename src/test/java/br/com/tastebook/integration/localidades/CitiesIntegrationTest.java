package br.com.tastebook.integration.localidades;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
@AutoConfigureMockMvc
class CitiesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void allIbgeMunicipalitiesAreLoaded() {
        Integer total = jdbc.queryForObject("select count(*) from cities", Integer.class);
        Integer states = jdbc.queryForObject("select count(distinct state) from cities", Integer.class);

        assertThat(total).isEqualTo(5571);
        assertThat(states).isEqualTo(27);
    }

    @Test
    void searchIgnoresCaseAndAccentsAndListsPrefixMatchesFirst() throws Exception {
        search("PALMAS", 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Palmas"))
                .andExpect(jsonPath("$.items[?(@.id == 1721000 && @.state == 'TO')]").exists())
                .andExpect(jsonPath("$.items[?(@.id == 4117602 && @.state == 'PR')]").exists());

        search("sao paulo", 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("São Paulo"));
    }

    @Test
    void searchIsPaginated() throws Exception {
        search("ma", 1, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.totalItems").isNumber());
    }

    @Test
    void likeWildcardsAreTreatedAsText() throws Exception {
        search("%%", 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void invalidSearchReturns400() throws Exception {
        search("a", 0, 20).andExpect(status().isBadRequest());
        search("x".repeat(61), 0, 20).andExpect(status().isBadRequest());
        search("palmas", 0, 51).andExpect(status().isBadRequest());
        search("palmas", -1, 20).andExpect(status().isBadRequest());
    }

    @Test
    void searchRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/cities").param("q", "palmas"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions search(String query, int page, int size) throws Exception {
        return mockMvc.perform(get("/api/cities")
                .param("q", query)
                .param("page", String.valueOf(page))
                .param("size", String.valueOf(size))
                .with(jwt().jwt(token -> token.subject(UUID.randomUUID().toString()))));
    }

}
