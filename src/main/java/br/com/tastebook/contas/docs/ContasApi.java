package br.com.tastebook.contas.docs;

import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.MyProfileResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import br.com.tastebook.contas.dto.UsernameAvailabilityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "Contas", description = "Cadastro, perfil próprio e perfil público")
public interface ContasApi {

    int USERNAME_INPUT_MAX = 40;
    String PROBLEM_JSON = "application/problem+json";

    @Operation(
            summary = "Meu perfil",
            description = "Devolve o perfil de quem está logado. 404 indica que o cadastro ainda não foi feito "
                    + "e o front deve abrir o onboarding.")
    @ApiResponse(responseCode = "200", description = "Perfil encontrado")
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Token sem identificador de usuário válido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Perfil ainda não cadastrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    MyProfileResponse getMine(@Parameter(hidden = true) Jwt jwt);

    @Operation(
            summary = "Cadastrar meu perfil",
            description = "Cria o perfil de quem está logado (onboarding). O id vem do token, nunca do corpo. "
                    + "O @usuário é convertido para minúsculas e não pode ser trocado depois. "
                    + "Limite: 10 escritas de perfil por minuto por usuário.")
    @ApiResponse(responseCode = "201", description = "Perfil criado",
            headers = @Header(name = "Location", description = "Endereço do perfil criado: /api/me"))
    @ApiResponse(responseCode = "400", description = "Campos inválidos, com o motivo em errors",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "409", description = "Perfil já cadastrado ou @usuário em uso",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade não encontrada na tabela do IBGE",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<MyProfileResponse> create(@Parameter(hidden = true) Jwt jwt, @Valid CreateProfileRequest request);

    @Operation(
            summary = "Editar meu perfil",
            description = "Altera só os campos enviados. Campo ausente ou null fica como está; "
                    + "cityId 0 remove a cidade. Limite: 10 escritas de perfil por minuto por usuário.")
    @ApiResponse(responseCode = "200", description = "Perfil atualizado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos, com o motivo em errors",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Perfil ainda não cadastrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cidade não encontrada na tabela do IBGE",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Limite de escritas atingido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    MyProfileResponse update(@Parameter(hidden = true) Jwt jwt, @Valid UpdateProfileRequest request);

    @Operation(
            summary = "Verificar se um @usuário está livre",
            description = "Usado no cadastro para avisar antes de enviar. Maiúsculas são ignoradas.")
    @ApiResponse(responseCode = "200", description = "Resultado da verificação")
    @ApiResponse(responseCode = "400", description = "Formato de @usuário inválido",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    UsernameAvailabilityResponse checkUsernameAvailability(
            @Parameter(description = "@usuário a verificar", example = "ana.silva")
            @NotBlank @Size(max = USERNAME_INPUT_MAX) String username);

    @Operation(
            summary = "Perfil público",
            description = "Perfil de outra pessoa pelo @usuário, com contagem de seguidores e seguindo. Exige login.")
    @ApiResponse(responseCode = "200", description = "Perfil encontrado")
    @ApiResponse(responseCode = "400", description = "@usuário longo demais",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Perfil não encontrado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    ProfileResponse getByUsername(
            @Parameter(description = "@usuário do perfil", example = "ana.silva")
            @Size(max = USERNAME_INPUT_MAX) String username);

}
