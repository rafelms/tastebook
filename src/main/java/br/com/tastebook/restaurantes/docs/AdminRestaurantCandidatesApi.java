package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.restaurantes.domain.CandidateStatus;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.dto.CandidateBatchEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateBatchResponse;
import br.com.tastebook.restaurantes.dto.CandidateEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateIdsRequest;
import br.com.tastebook.restaurantes.dto.CandidateResponse;
import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Candidatos de restaurantes (equipe)", description = "Validação dos candidatos importados, só para ADMIN")
public interface AdminRestaurantCandidatesApi {

    int PAGE_MAX = 500;
    int SIZE_MAX = 50;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "importRestaurantCandidates",
            summary = "Importar lote de candidatos",
            description = "Cria os candidatos que ainda não existem, pela origem e o id na origem. "
                    + "Candidato já existente, em qualquer situação, é ignorado sem alterar a linha. "
                    + "Ou o lote inteiro é gravado, ou nada é. CEP é opcional; 77000-000 conta como vazio. "
                    + "Limite: 30 escritas de restaurante por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Lote processado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos, com o motivo em errors",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "413", description = "Corpo acima de 16 KB",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade ou tipo de comida inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    ImportCandidatesResponse importBatch(
            @Parameter(hidden = true) Jwt jwt, @Valid ImportCandidatesRequest request);

    @Operation(
            operationId = "listRestaurantCandidates",
            summary = "Listar candidatos",
            description = "Por padrão, os pendentes. Cada item traz warnings: same_name_in_city (restaurante com o "
                    + "mesmo nome na cidade), same_name_and_address_in_city (mesmo nome e endereço) e "
                    + "same_name_candidate (outro candidato pendente com o mesmo nome na cidade). "
                    + "Limite: 120 buscas por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Página de candidatos")
    @ApiResponse(responseCode = "400", description = "Parâmetro inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de buscas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    PageResponse<CandidateResponse> list(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Parte do nome, endereço ou bairro", example = "sushi")
            @Size(max = Restaurant.NAME_MAX) @SafeText String q,
            @Parameter(description = "Situação; padrão pending") CandidateStatus status,
            @Parameter(description = "Tipo de comida") @Min(1) @Max(Short.MAX_VALUE) Integer cuisineId,
            @Parameter(description = "Só os sem bairro") boolean missingNeighborhood,
            @Parameter(description = "Só os sem CEP") boolean missingPostalCode,
            @Parameter(description = "Número da página, a partir de 0") @Min(0) @Max(PAGE_MAX) int page,
            @Parameter(description = "Itens por página, até 50") @Min(1) @Max(SIZE_MAX) int size);

    @Operation(
            operationId = "editRestaurantCandidate",
            summary = "Corrigir candidato pendente",
            description = "Altera só os campos enviados. Cidade, latitude e longitude valem só aqui. "
                    + "CEP 77000-000 é recusado. Limite: 30 escritas de restaurante por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Candidato corrigido")
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Candidato não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Candidato não está pendente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade ou tipo de comida inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CandidateResponse edit(
            @Parameter(hidden = true) Jwt jwt,
            @Parameter(description = "Identificador do candidato") UUID id,
            @Valid CandidateEditRequest request);

    @Operation(
            operationId = "editRestaurantCandidatesBatch",
            summary = "Aplicar bairro e/ou tipo a vários candidatos pendentes",
            description = "Até 50 ids. Cada item é independente: a resposta traz quantos foram feitos e a lista "
                    + "de falhas, com reason: not_found, invalid_status, missing_data, duplicate ou internal_error.")
    @ApiResponse(responseCode = "200", description = "Lote processado, com as falhas por item")
    @ApiResponse(responseCode = "400", description = "Lista vazia ou acima de 50, ou nenhum campo para alterar",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Tipo de comida inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CandidateBatchResponse editBatch(
            @Parameter(hidden = true) Jwt jwt, @Valid CandidateBatchEditRequest request);

    @Operation(
            operationId = "approveRestaurantCandidates",
            summary = "Aprovar candidatos",
            description = "Cria o restaurante ativo. Exige endereço, bairro, CEP e tipo (missing_data traz os campos "
                    + "que faltam em missingFields: address, neighborhood ou postalCode). Mesmo nome, endereço "
                    + "e cidade de restaurante existente dá duplicate. Erro de banco inesperado num item dá "
                    + "internal_error, sem detalhe na resposta; só esse item é desfeito. Até 50 ids.")
    @ApiResponse(responseCode = "200", description = "Lote processado, com as falhas por item")
    @ApiResponse(responseCode = "400", description = "Lista vazia ou acima de 50",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CandidateBatchResponse approve(@Parameter(hidden = true) Jwt jwt, @Valid CandidateIdsRequest request);

    @Operation(
            operationId = "discardRestaurantCandidates",
            summary = "Descartar candidatos pendentes",
            description = "Só pendente pode ser descartado. Até 50 ids.")
    @ApiResponse(responseCode = "200", description = "Lote processado, com as falhas por item")
    @ApiResponse(responseCode = "400", description = "Lista vazia ou acima de 50",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CandidateBatchResponse discard(@Parameter(hidden = true) Jwt jwt, @Valid CandidateIdsRequest request);

    @Operation(
            operationId = "restoreRestaurantCandidates",
            summary = "Devolver candidatos descartados para pendentes",
            description = "Só descartado volta para pendente. Até 50 ids.")
    @ApiResponse(responseCode = "200", description = "Lote processado, com as falhas por item")
    @ApiResponse(responseCode = "400", description = "Lista vazia ou acima de 50",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Sem o papel ADMIN",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    CandidateBatchResponse restore(@Parameter(hidden = true) Jwt jwt, @Valid CandidateIdsRequest request);

}
