package br.com.tastebook;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
class OpenApiConfig {

    static final String BEARER_SCHEME = "supabaseJwt";

    private static final String FOURSQUARE_NOTICE = loadNotice("fontes/foursquare-notice.txt");

    @Bean
    OpenAPI tastebookOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Tastebook API")
                        .version("v1")
                        .description("API do Tastebook. Rotas protegidas exigem o JWT emitido pelo Supabase Auth.\n\n"
                                + "Dados de terceiros: parte dos locais de restaurantes vem do Overture Maps, com dados "
                                + "da Meta, do Foursquare, da AllThePlaces e da Microsoft. O aviso abaixo vale para os "
                                + "dados do Foursquare, alterados pelo Tastebook em 29/12/2026 (locais filtrados, tipos "
                                + "convertidos e validados pela equipe). Licença Apache-2.0: "
                                + "http://www.apache.org/licenses/LICENSE-2.0\n\n"
                                + FOURSQUARE_NOTICE))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME, bearerScheme()))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }

    private static String loadNotice(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private SecurityScheme bearerScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Access token do Supabase Auth (sem o prefixo Bearer)");
    }

}
