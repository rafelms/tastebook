package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.CandidateSource;
import br.com.tastebook.restaurantes.domain.PostalCode;
import br.com.tastebook.restaurantes.domain.Restaurant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Schema(description = "Local candidato vindo de uma base de dados abertos")
public record CandidateRequest(
        @Schema(description = "Base de origem", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        CandidateSource source,

        @Schema(description = "Identificador do local na base de origem", maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = 100)
        String sourceId,

        @Schema(description = "Nome", maxLength = Restaurant.NAME_MAX, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = Restaurant.NAME_MAX)
        String name,

        @Schema(description = "Código IBGE da cidade", example = "1721000", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(CityInfo.IBGE_CODE_MIN)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Tipo de comida, vindo de GET /api/cuisines", example = "9",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(1)
        @Max(Short.MAX_VALUE)
        Integer cuisineId,

        @Schema(description = "Latitude", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(Restaurant.LAT_MIN)
        @DecimalMax(Restaurant.LAT_MAX)
        Double lat,

        @Schema(description = "Longitude", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(Restaurant.LNG_MIN)
        @DecimalMax(Restaurant.LNG_MAX)
        Double lng,

        @Schema(description = "Confiança da base de origem, de 0 a 1", example = "0.85",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin("0")
        @DecimalMax("1")
        BigDecimal confidence,

        @Schema(description = "Endereço, se a base trouxer", maxLength = Restaurant.ADDRESS_MAX)
        @Size(min = 1, max = Restaurant.ADDRESS_MAX)
        @VisibleText
        @SafeText
        String address,

        @Schema(description = "Bairro, se a base trouxer", maxLength = Restaurant.NEIGHBORHOOD_MAX)
        @Size(min = 1, max = Restaurant.NEIGHBORHOOD_MAX)
        @VisibleText
        @SafeText
        String neighborhood,

        @Schema(description = "CEP com 8 dígitos, com ou sem hífen; 77000-000 conta como vazio",
                pattern = PostalCode.IMPORT_DOCUMENTED_PATTERN)
        @Pattern(regexp = PostalCode.IMPORT_DOCUMENTED_PATTERN)
        String postalCode) {

    public CandidateRequest {
        sourceId = PlainText.strip(sourceId);
        name = PlainText.strip(name);
        address = PlainText.strip(address);
        neighborhood = PlainText.strip(neighborhood);
        postalCode = PostalCode.fromImport(postalCode);
    }

}
