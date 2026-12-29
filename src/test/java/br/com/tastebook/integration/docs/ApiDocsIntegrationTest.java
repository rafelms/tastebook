package br.com.tastebook.integration.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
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
                .andExpect(jsonPath("$.paths['/api/cuisines'].get.tags[0]").value("Cozinhas"))
                .andExpect(jsonPath("$.paths['/api/admin/restaurants'].get.responses['429']").exists())
                .andExpect(jsonPath("$.paths['/api/admin/restaurants'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/admin/restaurants/{id}'].patch.responses['404']").exists())
                .andExpect(jsonPath("$.components.schemas.MyProfileResponse.properties.admin").exists())
                .andExpect(jsonPath("$.components.schemas.ProfileResponse.properties.admin").doesNotExist())
                .andExpect(jsonPath("$.components.securitySchemes.supabaseJwt.scheme").value("bearer"));
    }

    @Test
    void operationIdsAreStableAndWithoutNumericSuffix() throws Exception {
        String docs = mockMvc.perform(get("/v3/api-docs"))
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<List<String>>read(docs, "$..operationId"))
                .containsExactlyInAnyOrder(
                        "getMine", "create", "update", "checkUsernameAvailability", "getByUsername", "search",
                        "searchAdminRestaurants", "createRestaurant", "updateRestaurant", "importRestaurantCandidates",
                        "listRestaurantCandidates", "editRestaurantCandidate", "editRestaurantCandidatesBatch",
                        "approveRestaurantCandidates", "discardRestaurantCandidates", "restoreRestaurantCandidates",
                        "listCuisines",
                        "searchRestaurants", "getRestaurant", "createVisit",
                        "listRestaurantDishes", "listDishRatings", "listRestaurantVisits", "listFeed")
                .noneMatch(id -> id.matches(".*_\\d+"));
        assertThat(JsonPath.<String>read(docs, "$.paths['/api/cities'].get.operationId")).isEqualTo("search");
        assertThat(JsonPath.<String>read(docs, "$.paths['/api/me'].get.operationId")).isEqualTo("getMine");
        assertThat(JsonPath.<String>read(docs, "$.paths['/api/me'].post.operationId")).isEqualTo("create");
        assertThat(JsonPath.<String>read(docs, "$.paths['/api/me'].patch.operationId")).isEqualTo("update");
    }

    @Test
    void swaggerUiIsPublicWhenEnabled() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void openApiDescriptionCarriesTheFoursquareNoticeWhole() throws Exception {
        String docs = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        String description = JsonPath.read(docs, "$.info.description");
        String notice = new org.springframework.core.io.ClassPathResource("fontes/foursquare-notice.txt")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        assertThat(description).contains(notice);
        assertThat(description).contains("parte dos locais de restaurantes vem do Overture Maps");
        assertThat(description).doesNotContain("os locais de restaurantes vêm do Foursquare");
        assertThat(JsonPath.<Map<String, Object>>read(docs,
                "$.components.schemas.CandidateBatchEditRequest.properties")).doesNotContainKey("changed");
        assertThat(JsonPath.<String>read(docs,
                "$.components.schemas.CreateRestaurantRequest.properties.postalCode.pattern"))
                .isEqualTo(br.com.tastebook.restaurantes.domain.PostalCode.DOCUMENTED_PATTERN);
        assertThat(description).contains("alterados pelo Tastebook em 29/12/2026");
        assertThat(description).contains("http://www.apache.org/licenses/LICENSE-2.0");
    }

}
