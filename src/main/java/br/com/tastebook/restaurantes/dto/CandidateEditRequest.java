package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.comum.PlainText;
import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.PostalCode;
import br.com.tastebook.restaurantes.domain.Restaurant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Correção de um candidato pendente; só os campos enviados mudam")
public record CandidateEditRequest(
        @Schema(description = "Nome", maxLength = Restaurant.NAME_MAX)
        @Size(min = 1, max = Restaurant.NAME_MAX)
        @VisibleText
        @SafeText
        String name,

        @Schema(description = "Endereço", maxLength = Restaurant.ADDRESS_MAX)
        @Size(min = 1, max = Restaurant.ADDRESS_MAX)
        @VisibleText
        @SafeText
        String address,

        @Schema(description = "Bairro", maxLength = Restaurant.NEIGHBORHOOD_MAX)
        @Size(min = 1, max = Restaurant.NEIGHBORHOOD_MAX)
        @VisibleText
        @SafeText
        String neighborhood,

        @Schema(description = "CEP com 8 dígitos, com ou sem hífen", pattern = PostalCode.DOCUMENTED_PATTERN)
        @Pattern(regexp = PostalCode.DOCUMENTED_PATTERN, message = PostalCode.MESSAGE)
        String postalCode,

        @Schema(description = "Código IBGE da cidade", example = "1721000")
        @Min(CityInfo.IBGE_CODE_MIN)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Tipo de comida", example = "9")
        @Min(1)
        @Max(Short.MAX_VALUE)
        Integer cuisineId,

        @Schema(description = "Latitude")
        @DecimalMin(Restaurant.LAT_MIN)
        @DecimalMax(Restaurant.LAT_MAX)
        Double lat,

        @Schema(description = "Longitude")
        @DecimalMin(Restaurant.LNG_MIN)
        @DecimalMax(Restaurant.LNG_MAX)
        Double lng) {

    public CandidateEditRequest {
        name = PlainText.strip(name);
        address = PlainText.strip(address);
        neighborhood = PlainText.strip(neighborhood);
        postalCode = PostalCode.normalize(postalCode);
    }

}
