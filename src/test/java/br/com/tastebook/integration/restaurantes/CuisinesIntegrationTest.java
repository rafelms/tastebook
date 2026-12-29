package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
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
                .andExpect(jsonPath("$.totalItems").value(17))
                .andExpect(jsonPath("$.items[0].name").value("Árabe"))
                .andExpect(jsonPath("$.items[0].id").value(5))
                .andExpect(jsonPath("$.items[0].slug").value("arabe"))
                .andExpect(jsonPath("$.items[1].name").value("Bar"))
                .andExpect(jsonPath("$.items[2].name").value("Brasileira"))
                .andExpect(jsonPath("$.items[3].name").value("Café"))
                .andExpect(jsonPath("$.items[6].name").value("Doces e sorvetes"))
                .andExpect(jsonPath("$.items[8].name").value("Hambúrguer"))
                .andExpect(jsonPath("$.items[15].name").value("Vegana"))
                .andExpect(jsonPath("$.items[16].name").value("Outros"))
                .andExpect(jsonPath("$.items[16].slug").value("outros"))
                .andExpect(jsonPath("$.items[0].inPassport").doesNotExist());
    }

    @Test
    void outrosStaysLastAndPagesDoNotRepeatOrSkipCuisines() throws Exception {
        assertThat(slugsOfPage(0, 5)).containsExactly("arabe", "bar", "brasileira", "cafe", "chinesa");
        assertThat(slugsOfPage(1, 5)).containsExactly("churrasco", "doces-e-sorvetes", "frutos-do-mar", "hamburguer", "italiana");
        assertThat(slugsOfPage(2, 5)).containsExactly("japonesa", "lanches", "mexicana", "nordestina", "pizza");
        assertThat(slugsOfPage(3, 5)).containsExactly("vegana", "outros");
    }

    private List<String> slugsOfPage(int page, int size) throws Exception {
        String body = mockMvc.perform(get("/api/cuisines")
                        .param("page", String.valueOf(page)).param("size", String.valueOf(size))
                        .with(user(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.items[*].slug");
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
