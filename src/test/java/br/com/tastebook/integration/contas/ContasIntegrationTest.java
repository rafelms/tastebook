package br.com.tastebook.integration.contas;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import java.util.UUID;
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
class ContasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void myProfileWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myProfileBeforeOnboardingReturns404() throws Exception {
        mockMvc.perform(get("/api/me").with(user(newAuthUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Perfil ainda não cadastrado"));
    }

    @Test
    void createProfileReturns201WithLocationAndNormalizedUsername() throws Exception {
        UUID userId = newAuthUser();

        createProfile(userId, "  Ana.Silva ", "  Ana Silva ")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/me"))
                .andExpect(jsonPath("$.username").value("ana.silva"))
                .andExpect(jsonPath("$.displayName").value("Ana Silva"))
                .andExpect(jsonPath("$.avatarColor").value(0))
                .andExpect(jsonPath("$.followersCount").value(0))
                .andExpect(jsonPath("$.id").doesNotExist());

        mockMvc.perform(get("/api/me").with(user(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana.silva"));
    }

    @Test
    void creatingProfileTwiceReturns409() throws Exception {
        UUID userId = newAuthUser();
        createProfile(userId, "bia", "Bia").andExpect(status().isCreated());

        createProfile(userId, "bia2", "Bia")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Perfil já cadastrado"));
    }

    @Test
    void usernameInUseReturns409() throws Exception {
        createProfile(newAuthUser(), "caio", "Caio").andExpect(status().isCreated());

        createProfile(newAuthUser(), "CAIO", "Outro Caio")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("@usuário já está em uso"));
    }

    @Test
    void invalidProfileReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/me").with(user(newAuthUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "ana silva", "displayName": "   ", "cityId": 123, "avatarColor": 8}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.displayName").exists())
                .andExpect(jsonPath("$.errors.cityId").exists())
                .andExpect(jsonPath("$.errors.avatarColor").exists());
    }

    @Test
    void createProfileWithCityReturnsTheIbgeCity() throws Exception {
        mockMvc.perform(post("/api/me").with(user(newAuthUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "palmense", "displayName": "Palmense", "cityId": 1721000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.city.id").value(1721000))
                .andExpect(jsonPath("$.city.name").value("Palmas"))
                .andExpect(jsonPath("$.city.state").value("TO"));
    }

    @Test
    void unknownCityReturns422() throws Exception {
        mockMvc.perform(post("/api/me").with(user(newAuthUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "semcidade", "displayName": "Sem Cidade", "cityId": 9999999}
                                """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Cidade não encontrada"));
    }

    @Test
    void patchChangesOnlySentFieldsAndCityZeroClearsIt() throws Exception {
        UUID userId = newAuthUser();
        mockMvc.perform(post("/api/me").with(user(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "duda", "displayName": "Duda", "cityId": 1721000, "avatarColor": 2}
                                """))
                .andExpect(status().isCreated());

        patchProfile(userId, """
                {"cityId": 3550308}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city.name").value("São Paulo"));

        patchProfile(userId, """
                {"displayName": "Duda Lima", "cityId": 0}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Duda Lima"))
                .andExpect(jsonPath("$.city").doesNotExist())
                .andExpect(jsonPath("$.avatarColor").value(2))
                .andExpect(jsonPath("$.username").value("duda"));
    }

    @Test
    void patchWithBlankDisplayNameReturns400() throws Exception {
        UUID userId = newAuthUser();
        createProfile(userId, "edu", "Edu").andExpect(status().isCreated());

        patchProfile(userId, """
                {"displayName": "   "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.displayName").exists());
    }

    @Test
    void patchBeforeOnboardingReturns404() throws Exception {
        patchProfile(newAuthUser(), """
                {"displayName": "Fabi"}
                """)
                .andExpect(status().isNotFound());
    }

    @Test
    void publicProfileShowsFollowCountsWithoutIds() throws Exception {
        UUID gabi = newAuthUser();
        createProfile(gabi, "gabi", "Gabi").andExpect(status().isCreated());
        UUID follower = newAuthUser();
        createProfile(follower, "hugo", "Hugo").andExpect(status().isCreated());
        jdbc.update("insert into follows (follower_id, followee_id) values (?, ?)", follower, gabi);

        mockMvc.perform(get("/api/profiles/{username}", "GABI").with(user(follower)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("gabi"))
                .andExpect(jsonPath("$.followersCount").value(1))
                .andExpect(jsonPath("$.followingCount").value(0))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void publicProfileRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/profiles/{username}", "gabi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownPublicProfileReturns404() throws Exception {
        mockMvc.perform(get("/api/profiles/{username}", "ninguem").with(user(newAuthUser())))
                .andExpect(status().isNotFound());
    }

    @Test
    void usernameAvailabilityReflectsExistingProfiles() throws Exception {
        createProfile(newAuthUser(), "iris", "Iris").andExpect(status().isCreated());

        checkAvailability("Iris")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
        checkAvailability("iris.nova")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void usernameAvailabilityWithInvalidFormatReturns400() throws Exception {
        checkAvailability("ab").andExpect(status().isBadRequest());
        checkAvailability("x".repeat(41)).andExpect(status().isBadRequest());
    }

    @Test
    void tokenWithoutUuidSubjectReturns403() throws Exception {
        mockMvc.perform(get("/api/me").with(jwt().jwt(token -> token.subject("not-a-uuid"))))
                .andExpect(status().isForbidden());
    }

    private ResultActions createProfile(UUID userId, String username, String displayName) throws Exception {
        return mockMvc.perform(post("/api/me").with(user(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "%s", "displayName": "%s"}
                        """.formatted(username, displayName)));
    }

    private ResultActions patchProfile(UUID userId, String body) throws Exception {
        return mockMvc.perform(patch("/api/me").with(user(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions checkAvailability(String username) throws Exception {
        return mockMvc.perform(get("/api/profiles/username-availability")
                .param("username", username)
                .with(user(newAuthUser())));
    }

    private UUID newAuthUser() {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        return id;
    }

    private RequestPostProcessor user(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()));
    }

}
