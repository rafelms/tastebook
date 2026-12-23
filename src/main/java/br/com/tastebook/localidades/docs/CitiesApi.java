package br.com.tastebook.localidades.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.localidades.dto.CityResponse;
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
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Cidades", description = "Municípios brasileiros da tabela do IBGE, para o autocompletar do perfil")
public interface CitiesApi {

    int QUERY_MAX = 60;
    int PAGE_MAX = 500;
    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            summary = "Buscar cidades",
            description = "Busca por parte do nome, sem diferenciar maiúsculas e acentos ('sao paulo' acha "
                    + "'São Paulo'). Nomes que começam com o texto vêm primeiro. Mínimo de 2 letras. "
                    + "Limite: 120 buscas por minuto por usuário; o front deve esperar a pessoa parar de digitar.")
    @ApiResponse(responseCode = "200", description = "Página de cidades encontradas")
    @ApiResponse(responseCode = "400", description = "Texto curto ou longo demais, ou página inválida",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de buscas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    PageResponse<CityResponse> search(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Parte do nome da cidade", example = "palmas")
            @NotBlank @Size(max = QUERY_MAX) @SafeText String q,
            @Parameter(description = "Número da página, a partir de 0", example = "0")
            @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50", example = "20")
            @Min(1) @Max(SIZE_MAX) int size);

}
