package br.com.tastebook.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class TestUsers {

    private TestUsers() {
    }

    public static UUID newProfile(JdbcTemplate jdbc, String username) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        jdbc.update("insert into profiles (id, username, display_name) values (?, ?, ?)", id, username, username);
        return id;
    }

    public static UUID newAdmin(JdbcTemplate jdbc, String username) {
        UUID id = newProfile(jdbc, username);
        jdbc.update("insert into user_roles (profile_id, role) values (?, 'ADMIN')", id);
        return id;
    }

    public static RequestPostProcessor user(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()));
    }

}
