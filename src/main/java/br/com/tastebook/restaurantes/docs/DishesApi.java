package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.restaurantes.domain.Dish;
import br.com.tastebook.restaurantes.dto.DishResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Cardápio", description = "Pratos avaliados em cada restaurante")
public interface DishesApi {

    int PAGE_MAX = 500;
    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "listRestaurantDishes",
            summary = "Cardápio do restaurante",
            description = "Da maior nota para a menor, com os pratos sem nota no fim. Com q, quem começa com o texto vem primeiro. Limite: 120 leituras por minuto.")
    @ApiResponse(responseCode = "200", description = "Página de pratos")
    @ApiResponse(responseCode = "400", description = "Texto sem letras, longo demais, ou página inválida",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Restaurante não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de leituras atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    PageResponse<DishResponse> menu(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Identificador do restaurante") UUID id,
            @Parameter(description = "Parte do nome do prato", example = "temaki")
            @Size(max = Dish.NAME_MAX) @SafeText String q,
            @Parameter(description = "Número da página, a partir de 0", example = "0")
            @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

}
