package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.restaurantes.domain.Restaurant;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

@Schema(description = "Mesmo bairro e/ou tipo de comida para vários candidatos pendentes")
public record CandidateBatchEditRequest(
        @ArraySchema(minItems = 1, maxItems = CandidateIdsRequest.IDS_MAX,
                arraySchema = @Schema(description = "Candidatos pendentes"))
        @NotNull
        @Size(min = 1, max = CandidateIdsRequest.IDS_MAX)
        List<@NotNull UUID> ids,

        @Schema(description = "Bairro para todos", maxLength = Restaurant.NEIGHBORHOOD_MAX)
        @Size(min = 1, max = Restaurant.NEIGHBORHOOD_MAX)
        @VisibleText
        @SafeText
        String neighborhood,

        @Schema(description = "Tipo de comida para todos, vindo de GET /api/cuisines", example = "9")
        @Min(1)
        @Max(Short.MAX_VALUE)
        Integer cuisineId) {

    public CandidateBatchEditRequest {
        ids = CandidateIdsRequest.distinctWithinLimit(ids);
        neighborhood = PlainText.strip(neighborhood);
    }

    @JsonIgnore
    @AssertTrue(message = "Informe o bairro, o tipo de comida ou os dois")
    public boolean isChanged() {
        return neighborhood != null || cuisineId != null;
    }

}
