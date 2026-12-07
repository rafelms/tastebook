package br.com.tastebook.integration.docs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
class ApiDocsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsArePublicWhenEnabledAndGroupedByController() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Tastebook API"))
                .andExpect(jsonPath("$.tags[?(@.name == 'Contas')]").exists())
                .andExpect(jsonPath("$.paths['/api/me'].get.tags[0]").value("Contas"))
                .andExpect(jsonPath("$.paths['/api/me'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/profiles/{username}'].get.summary").value("Perfil público"))
                .andExpect(jsonPath("$.components.securitySchemes.supabaseJwt.scheme").value("bearer"));
    }

    @Test
    void swaggerUiIsPublicWhenEnabled() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

}
