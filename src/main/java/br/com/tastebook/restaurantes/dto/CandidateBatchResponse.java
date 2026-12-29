package br.com.tastebook.restaurantes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Resultado de uma ação em lote")
public record CandidateBatchResponse(
        @Schema(description = "Itens feitos", example = "3") int done,
        @Schema(description = "Itens que não foram feitos, com o motivo") List<CandidateFailureResponse> failures) {
}
