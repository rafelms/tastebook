package br.com.tastebook.restaurantes.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado da importação do lote")
public record ImportCandidatesResponse(
        @Schema(description = "Itens recebidos no lote", example = "25") int received,
        @Schema(description = "Candidatos criados", example = "20") int created,
        @Schema(description = "Itens já existentes, ignorados sem alterar a linha", example = "5") int ignored) {

}
