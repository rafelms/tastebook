package br.com.tastebook.integration.restaurantes;

import static br.com.tastebook.support.RestaurantBodies.restaurant;
import static br.com.tastebook.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import br.com.tastebook.support.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@AutoConfigureMockMvc
class AdminRestaurantsPostalCodeIntegrationTest {

    private static final String ROUTE = "/api/admin/restaurants";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID adminId;

    @BeforeEach
    void createAdmin() {
        adminId = TestUsers.newAdmin(jdbc, "cepteste");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from restaurants where name like 'B9 CEP%'");
        jdbc.update("delete from auth.users where id = ?", adminId);
    }

    @Test
    void createWithoutPostalCodeIsRefused() throws Exception {
        mockMvc.perform(post(ROUTE).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "B9 CEP Sem", "address": "Rua 1", "neighborhood": "Centro",
                                 "cityId": 1721000, "cuisineId": 1, "lat": -10, "lng": -48}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.postalCode").exists());
    }

    @Test
    void createWithGenericPostalCodeIsRefusedAndHyphenIsAccepted() throws Exception {
        mockMvc.perform(post(ROUTE).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content(restaurant("B9 CEP Generico", "Rua 1").replace("77001000", "77000-000")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(ROUTE).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content(restaurant("B9 CEP Hifen", "Rua 1").replace("77001000", "77001-000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postalCode").value("77001000"));
    }

    @Test
    void editOfRestaurantWithoutPostalCodeAsksForItUnlessOnlyStatusChanges() throws Exception {
        UUID id = jdbc.queryForObject("""
                insert into restaurants (name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values ('B9 CEP Antigo', 'Rua 1', 'Centro', 1721000, -10, -48, 1)
                returning id
                """, UUID.class);

        mockMvc.perform(patch(ROUTE + "/{id}", id).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"neighborhood\": \"Plano Diretor Norte\"}"))
                .andExpect(status().is(422));

        mockMvc.perform(patch(ROUTE + "/{id}", id).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"hidden\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").doesNotExist());

        mockMvc.perform(patch(ROUTE + "/{id}", id).with(user(adminId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postalCode\": \"77002-000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("77002000"));
    }

    @Test
    void restaurantPageReturnsPostalCodeWhichMayBeNull() throws Exception {
        UUID comCep = jdbc.queryForObject("""
                insert into restaurants (name, address, neighborhood, postal_code, city_id, lat, lng, cuisine_id)
                values ('B9 CEP Com', 'Rua 1', 'Centro', '77001000', 1721000, -10, -48, 1)
                returning id
                """, UUID.class);
        UUID semCep = jdbc.queryForObject("""
                insert into restaurants (name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values ('B9 CEP Sem Cep', 'Rua 2', 'Centro', 1721000, -10, -48, 1)
                returning id
                """, UUID.class);

        mockMvc.perform(get("/api/restaurants/{id}", comCep).with(user(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("77001000"));
        mockMvc.perform(get("/api/restaurants/{id}", semCep).with(user(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").doesNotExist());
    }

}
