package br.com.tastebook.visitas.docs;

import br.com.tastebook.comum.Cursor;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.visitas.dto.DishRatingResponse;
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

@Tag(name = "Avaliações de prato", description = "Notas que cada prato recebeu")
public interface DishRatingsApi {

    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "listDishRatings",
            summary = "Avaliações de um prato",
            description = "Só as avaliações com nota, da mais recente para a mais antiga. Limite: 120 leituras por minuto.")
    @ApiResponse(responseCode = "200", description = "Avaliações do prato")
    @ApiResponse(responseCode = "400", description = "Cursor, tamanho ou identificador inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Prato não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de leituras atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CursorPage<DishRatingResponse> list(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Identificador do prato") UUID id,
            @Parameter(description = "nextCursor da página anterior; vazio para o começo")
            @Size(max = Cursor.TEXT_MAX) String cursor,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

}
