package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.TestUsers.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
class CuisinesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anyLoggedUserListsCuisinesInAlphabeticalOrder() throws Exception {
        mockMvc.perform(get("/api/cuisines").with(user(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(8))
                .andExpect(jsonPath("$.items[0].name").value("Árabe"))
                .andExpect(jsonPath("$.items[0].id").value(5))
                .andExpect(jsonPath("$.items[0].slug").value("arabe"))
                .andExpect(jsonPath("$.items[1].name").value("Brasileira"))
                .andExpect(jsonPath("$.items[0].inPassport").doesNotExist());
    }

    @Test
    void invalidPageReturns400() throws Exception {
        mockMvc.perform(get("/api/cuisines").param("size", "51").with(user(UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/cuisines")).andExpect(status().isUnauthorized());
    }

}
