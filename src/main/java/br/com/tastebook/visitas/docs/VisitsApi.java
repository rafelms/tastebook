package br.com.tastebook.visitas.docs;

import br.com.tastebook.visitas.dto.CreateVisitRequest;
import br.com.tastebook.visitas.dto.VisitResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Visitas", description = "Publicação de visitas a restaurantes")
public interface VisitsApi {

    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            operationId = "createVisit",
            summary = "Publicar visita",
            description = "Pratos com o mesmo nome (sem diferenciar maiúsculas e acentos) somam ao que já existe no "
                    + "cardápio. Limite: 10 visitas por hora por usuário.")
    @ApiResponse(responseCode = "201", description = "Visita publicada",
            headers = @Header(name = "Location", description = "Endereço da visita"))
    @ApiResponse(responseCode = "400", description = "Campos inválidos, com o motivo em errors; acima de 20 pratos ou com JSON inválido, "
                    + "só detail",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "413", description = "Corpo acima de 16 KB",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422",
            description = "Sem perfil, restaurante inexistente ou oculto, ou prato repetido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de visitas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<VisitResponse> publish(@Parameter(hidden = true) Jwt jwt, @Valid CreateVisitRequest request);

}
