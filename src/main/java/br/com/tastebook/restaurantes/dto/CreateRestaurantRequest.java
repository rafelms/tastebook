package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.PostalCode;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantDetails;
import br.com.tastebook.restaurantes.domain.RestaurantInputs;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados de um restaurante novo")
public record CreateRestaurantRequest(
        @Schema(description = "Nome", example = "Sushi do Lago", maxLength = Restaurant.NAME_MAX,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = Restaurant.NAME_MAX)
        String name,

        @Schema(description = "Endereço", example = "Quadra 104 Sul, Rua SE 1, 10",
                maxLength = Restaurant.ADDRESS_MAX, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = Restaurant.ADDRESS_MAX)
        String address,

        @Schema(description = "Bairro", example = "Plano Diretor Sul", maxLength = Restaurant.NEIGHBORHOOD_MAX,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @VisibleText
        @SafeText
        @Size(max = Restaurant.NEIGHBORHOOD_MAX)
        String neighborhood,

        @Schema(description = "CEP com 8 dígitos, com ou sem hífen", example = "77001-000",
                pattern = PostalCode.DOCUMENTED_PATTERN,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Pattern(regexp = PostalCode.DOCUMENTED_PATTERN, message = PostalCode.MESSAGE)
        String postalCode,

        @Schema(description = "Código IBGE da cidade, vindo de GET /api/cities", example = "1721000",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(CityInfo.IBGE_CODE_MIN)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Tipo de comida, vindo de GET /api/cuisines", example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Min(1)
        @Max(Short.MAX_VALUE)
        Integer cuisineId,

        @Schema(description = "Latitude", example = "-10.184", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(Restaurant.LAT_MIN)
        @DecimalMax(Restaurant.LAT_MAX)
        Double lat,

        @Schema(description = "Longitude", example = "-48.333", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @DecimalMin(Restaurant.LNG_MIN)
        @DecimalMax(Restaurant.LNG_MAX)
        Double lng) {

    public CreateRestaurantRequest {
        name = RestaurantInputs.strip(name);
        address = RestaurantInputs.strip(address);
        neighborhood = RestaurantInputs.strip(neighborhood);
        postalCode = PostalCode.normalize(postalCode);
    }

    public RestaurantDetails toDetails() {
        return new RestaurantDetails(name, address, neighborhood, postalCode, cityId, cuisineId.shortValue(), lat, lng,
                RestaurantStatus.active);
    }

}
