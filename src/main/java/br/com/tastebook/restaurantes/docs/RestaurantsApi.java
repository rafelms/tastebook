package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.restaurantes.dto.RestaurantDetailResponse;
import br.com.tastebook.restaurantes.dto.RestaurantSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Restaurantes", description = "Busca e página dos restaurantes")
public interface RestaurantsApi {

    int PAGE_MAX = 500;
    int SIZE_MAX = 50;
    int TERM_MIN = 2;
    int TERM_MAX = 120;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "searchRestaurants",
            summary = "Buscar restaurantes",
            description = "Busca por parte do nome ou do bairro, sem diferenciar maiúsculas e acentos. Nomes que "
                    + "começam com o texto vêm primeiro. De 2 a 120 caracteres. Limite: 120 buscas por minuto.")
    @ApiResponse(responseCode = "200", description = "Página de restaurantes ativos")
    @ApiResponse(responseCode = "400", description = "Texto curto ou longo demais, ou página inválida",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de buscas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    PageResponse<RestaurantSummaryResponse> search(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Parte do nome ou do bairro", example = "sushi")
            @NotBlank @Size(min = TERM_MIN, max = TERM_MAX) @SafeText String q,
            @Parameter(description = "Número da página, a partir de 0", example = "0")
            @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

    @Operation(
            operationId = "getRestaurant",
            summary = "Página do restaurante",
            description = "Limite: 120 leituras por minuto.")
    @ApiResponse(responseCode = "200", description = "Restaurante encontrado")
    @ApiResponse(responseCode = "400", description = "Identificador inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Restaurante não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de leituras atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    RestaurantDetailResponse get(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Identificador do restaurante") UUID id);

}
