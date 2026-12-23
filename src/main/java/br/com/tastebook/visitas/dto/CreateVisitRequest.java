package br.com.tastebook.visitas.dto;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.visitas.domain.Visit;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Schema(description = "Visita a publicar")
public record CreateVisitRequest(
        @Schema(description = "Restaurante visitado", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        UUID restaurantId,

        @Schema(description = "Nota geral em estrelas", example = "4", minimum = "1", maximum = "5",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(Visit.STARS_MIN)
        @Max(Visit.STARS_MAX)
        Integer stars,

        @Schema(description = "Comentário; em branco vira \"Visita registrada.\"", maxLength = Visit.COMMENT_MAX)
        @SafeText(multiline = true)
        @Size(max = Visit.COMMENT_MAX)
        String comment,

        @ArraySchema(maxItems = CreateVisitRequest.DISHES_MAX, arraySchema = @Schema(description = "Pratos avaliados"))
        @Size(max = CreateVisitRequest.DISHES_MAX)
        List<@NotNull @Valid VisitDishRequest> dishes) {

    public static final int DISHES_MAX = 20;

    public CreateVisitRequest {
        comment = PlainText.stripMultiline(comment);
        dishes = Objects.requireNonNullElse(dishes, List.of());
        if (dishes.size() > DISHES_MAX) {
            throw new ApiException(ErrorType.BAD_REQUEST, "A visita aceita no máximo " + DISHES_MAX + " pratos");
        }
    }

}
