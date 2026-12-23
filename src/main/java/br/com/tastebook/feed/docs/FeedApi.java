package br.com.tastebook.feed.docs;

import br.com.tastebook.comum.Cursor;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.feed.dto.FeedItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Feed", description = "Visitas publicadas por todos")
public interface FeedApi {

    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "listFeed",
            summary = "Feed com as visitas de todos",
            description = "Da mais recente para a mais antiga, sem as de restaurantes ocultos. "
                    + "Limite: 120 leituras por minuto.")
    @ApiResponse(responseCode = "200", description = "Visitas")
    @ApiResponse(responseCode = "400", description = "Cursor ou tamanho inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de leituras atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CursorPage<FeedItemResponse> list(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "nextCursor da página anterior; vazio para o começo")
            @Size(max = Cursor.TEXT_MAX) String cursor,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

}
