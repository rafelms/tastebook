package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

@Schema(description = "Candidatos de uma ação em lote")
public record CandidateIdsRequest(
        @ArraySchema(minItems = 1, maxItems = CandidateIdsRequest.IDS_MAX,
                arraySchema = @Schema(description = "Identificadores dos candidatos; repetidos contam uma vez"))
        @NotNull
        @Size(min = 1, max = CandidateIdsRequest.IDS_MAX)
        List<@NotNull UUID> ids) {

    public static final int IDS_MAX = 50;

    public CandidateIdsRequest {
        ids = distinctWithinLimit(ids);
    }

    static List<UUID> distinctWithinLimit(List<UUID> ids) {
        if (ids == null) {
            return null;
        }
        if (ids.size() > IDS_MAX) {
            throw new ApiException(ErrorType.BAD_REQUEST, "O lote aceita no máximo " + IDS_MAX + " candidatos");
        }
        return ids.stream().distinct().toList();
    }

}
