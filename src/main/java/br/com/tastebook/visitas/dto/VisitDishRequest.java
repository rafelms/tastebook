package br.com.tastebook.visitas.dto;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.visitas.domain.DishRating;
import br.com.tastebook.visitas.internal.DishNames;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Prato avaliado na visita")
public record VisitDishRequest(
        @Schema(description = "Nome do prato; espaços e caracteres invisíveis são limpos, e o limite de 80 "
                + "vale depois da limpeza", example = "Temaki de salmão", maxLength = VisitDishRequest.NAME_MAX,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = VisitDishRequest.NAME_MAX)
        String name,

        @Schema(description = "Nota em décimos, de 0 a 100 (95 = 9,5); opcional", example = "95")
        @Min(DishRating.SCORE_MIN)
        @Max(DishRating.SCORE_MAX)
        Integer score) {

    public static final int NAME_MAX = 80;

    public VisitDishRequest {
        name = DishNames.clean(name);
    }

}
