package br.com.tastebook.integration.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.RequestBodyLimitFilter;
import br.com.tastebook.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
class RequestBodyLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void bodyAboveLimitReturns413ProblemDetail() throws Exception {
        mockMvc.perform(post("/api/me").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversizedJson()))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.title").value("Requisição grande demais"));
    }

    @Test
    void bodyAboveLimitIsRejectedEvenWithoutToken() throws Exception {
        mockMvc.perform(post("/api/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversizedJson()))
                .andExpect(status().isContentTooLarge());
    }

    private String oversizedJson() {
        return "{\"displayName\":\"" + "x".repeat(RequestBodyLimitFilter.MAX_BODY_BYTES) + "\"}";
    }

}
