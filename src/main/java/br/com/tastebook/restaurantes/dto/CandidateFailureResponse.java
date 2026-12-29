package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.restaurantes.domain.CandidateFailureReason;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Item do lote que não foi feito")
public record CandidateFailureResponse(
        @Schema(description = "Identificador do candidato") UUID id,

        @Schema(description = "Motivo: not_found, invalid_status, missing_data, duplicate ou internal_error")
        CandidateFailureReason reason,

        @Schema(description = "Campos que faltam, só com missing_data: address, neighborhood ou postalCode")
        List<String> missingFields) {

    public static CandidateFailureResponse of(UUID id, CandidateFailureReason reason) {
        return new CandidateFailureResponse(id, reason, List.of());
    }

}
