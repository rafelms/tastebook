package br.com.tastebook.integration.contas;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.contas.AdminGuard;
import br.com.tastebook.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class AdminGuardIntegrationTest {

    private static final String ADMIN_ONLY_ROUTE = "/api/test/admin-only";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void userWithAdminRoleIsAllowed() throws Exception {
        UUID adminId = newProfile("equipe");
        jdbc.update("insert into user_roles (profile_id, role) values (?, 'ADMIN')", adminId);

        mockMvc.perform(get(ADMIN_ONLY_ROUTE).with(user(adminId)))
                .andExpect(status().isOk());
    }

    @Test
    void userWithoutAdminRoleReceives403() throws Exception {
        mockMvc.perform(get(ADMIN_ONLY_ROUTE).with(user(newProfile("comum"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void userWithoutProfileReceives403() throws Exception {
        mockMvc.perform(get(ADMIN_ONLY_ROUTE).with(user(UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    private UUID newProfile(String username) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        jdbc.update("insert into profiles (id, username, display_name) values (?, ?, ?)", id, username, username);
        return id;
    }

    private RequestPostProcessor user(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class AdminOnlyRouteConfiguration {

        @Bean
        AdminOnlyController adminOnlyController() {
            return new AdminOnlyController();
        }

    }

    @RestController
    static class AdminOnlyController {

        @PreAuthorize(AdminGuard.IS_ADMIN)
        @GetMapping(ADMIN_ONLY_ROUTE)
        String adminOnly() {
            return "ok";
        }

    }

}
