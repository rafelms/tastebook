package br.com.tastebook.restaurantes.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

@Schema(description = "Lote de candidatos a importar")
public record ImportCandidatesRequest(
        @ArraySchema(minItems = 1, maxItems = ImportCandidatesRequest.ITEMS_MAX,
                arraySchema = @Schema(description = "Candidatos do lote", requiredMode = Schema.RequiredMode.REQUIRED))
        @NotNull
        @Size(min = 1, max = ImportCandidatesRequest.ITEMS_MAX)
        List<@NotNull @Valid CandidateRequest> items) {

    public static final int ITEMS_MAX = 25;

}
