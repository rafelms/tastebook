package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.restaurantes.dto.CuisineResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ProblemDetail;

@Tag(name = "Cozinhas", description = "Tipos de comida dos restaurantes")
public interface CuisinesApi {

    int PAGE_MAX = 500;
    int SIZE_MAX = 50;

    @Operation(operationId = "listCuisines", summary = "Listar tipos de comida", description = "Em ordem alfabética, sem diferenciar acentos, com Outros sempre por último.")
    @ApiResponse(responseCode = "200", description = "Página de tipos")
    @ApiResponse(responseCode = "400", description = "Página inválida",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    PageResponse<CuisineResponse> list(
            @Parameter(description = "Número da página, a partir de 0", example = "0")
            @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

}
