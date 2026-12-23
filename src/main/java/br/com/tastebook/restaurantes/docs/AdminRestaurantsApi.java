package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CreateRestaurantRequest;
import br.com.tastebook.restaurantes.dto.RestaurantResponse;
import br.com.tastebook.restaurantes.dto.UpdateRestaurantRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Restaurantes (equipe)", description = "Cadastro de restaurantes, só para o papel ADMIN")
public interface AdminRestaurantsApi {

    int PAGE_MAX = 500;
    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "searchAdminRestaurants",
            summary = "Listar restaurantes",
            description = "Inclui os ocultos, em ordem alfabética. Limite: 120 buscas por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Página de restaurantes")
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de buscas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    PageResponse<RestaurantResponse> search(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Parte do nome ou do bairro", example = "sushi")
            @Size(max = Restaurant.NAME_MAX) @SafeText String q,
            @Parameter(description = "Filtra pela situação") RestaurantStatus status,
            @Parameter(description = "Número da página, a partir de 0", example = "0")
            @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

    @Operation(
            operationId = "createRestaurant",
            summary = "Cadastrar restaurante",
            description = "Limite: 30 escritas de restaurante por minuto por usuário.")
    @ApiResponse(responseCode = "201", description = "Restaurante cadastrado",
            headers = @Header(name = "Location", description = "Endereço do recurso criado"))
    @ApiResponse(responseCode = "400", description = "Campos inválidos, com o motivo em errors",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Restaurante repetido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade ou tipo de comida inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<RestaurantResponse> create(
            @Parameter(hidden = true) Jwt jwt, @Valid CreateRestaurantRequest request);

    @Operation(
            operationId = "updateRestaurant",
            summary = "Editar, ocultar ou reativar restaurante",
            description = "Altera só os campos enviados. Limite: 30 escritas de restaurante por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Restaurante alterado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Restaurante não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Restaurante repetido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade ou tipo de comida inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    RestaurantResponse update(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Identificador do restaurante") UUID id,
            @Valid UpdateRestaurantRequest request);

}
