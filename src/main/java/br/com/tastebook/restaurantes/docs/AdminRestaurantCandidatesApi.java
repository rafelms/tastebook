package br.com.tastebook.restaurantes.docs;

import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Candidatos de restaurantes (equipe)", description = "Importação de locais de dados abertos, só para ADMIN")
public interface AdminRestaurantCandidatesApi {

    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "importRestaurantCandidates",
            summary = "Importar lote de candidatos",
            description = "Cria os candidatos que ainda não existem, pela origem e o id na origem. "
                    + "Candidato já existente, em qualquer situação, é ignorado sem alterar a linha. "
                    + "Ou o lote inteiro é gravado, ou nada é. Limite: 30 escritas de restaurante por minuto por usuário.")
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

}
