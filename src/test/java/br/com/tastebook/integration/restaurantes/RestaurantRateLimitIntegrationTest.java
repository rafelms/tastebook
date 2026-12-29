package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.RestaurantBodies.restaurant;
import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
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
class RestaurantRateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void writesAboveLimitReturn429OnCreateAndUpdate() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "escritas");

        for (long i = 0; i < RateLimitPolicy.RESTAURANT_WRITE.getCapacity(); i++) {
            update(adminId).andExpect(status().isNotFound());
        }

        update(adminId).andExpect(status().isTooManyRequests());
        mockMvc.perform(post("/api/admin/restaurants").with(user(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurant("A", "B")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void searchesAboveLimitReturn429() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "buscas");

        long capacity = RateLimitPolicy.RESTAURANT_SEARCH.getCapacity();
        long accepted = 0;
        while (accepted < capacity * 2 && searchStatus(adminId) == 200) {
            accepted++;
        }

        assertThat(accepted).isGreaterThanOrEqualTo(capacity);
        assertThat(accepted).isLessThan(capacity * 2);
    }

    @Test
    void candidateImportsAboveLimitReturn429() throws Exception {
        UUID adminId = TestUsers.newAdmin(jdbc, "candidatoslimite");

        for (long i = 0; i < RateLimitPolicy.RESTAURANT_WRITE.getCapacity(); i++) {
            importCandidate(adminId, "local-" + i).andExpect(status().isOk());
        }

        importCandidate(adminId, "excedente").andExpect(status().isTooManyRequests());
    }

    private ResultActions importCandidate(UUID adminId, String sourceId) throws Exception {
        return mockMvc.perform(post("/api/admin/restaurant-candidates").with(user(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"items": [{"source": "overture", "sourceId": "%s", "name": "Local", "cityId": 1721000,
                         "cuisineId": 1, "lat": -10, "lng": -48, "confidence": 0.85}]}
                        """.formatted(sourceId)));
    }

    private int searchStatus(UUID adminId) throws Exception {
        return mockMvc.perform(get("/api/admin/restaurants").with(user(adminId)))
                .andReturn().getResponse().getStatus();
    }

    private ResultActions update(UUID adminId) throws Exception {
        return mockMvc.perform(patch("/api/admin/restaurants/{id}", UUID.randomUUID()).with(user(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

}
