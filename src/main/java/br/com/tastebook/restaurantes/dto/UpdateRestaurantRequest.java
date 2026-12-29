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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Objects;

@Schema(description = "Campos do restaurante a alterar; os ausentes ficam como estão")
public record UpdateRestaurantRequest(
        @Schema(description = "Novo nome", minLength = 1, maxLength = Restaurant.NAME_MAX)
        @Size(min = 1, max = Restaurant.NAME_MAX)
        @VisibleText
        @SafeText
        String name,

        @Schema(description = "Novo endereço", minLength = 1, maxLength = Restaurant.ADDRESS_MAX)
        @Size(min = 1, max = Restaurant.ADDRESS_MAX)
        @VisibleText
        @SafeText
        String address,

        @Schema(description = "Novo bairro", minLength = 1, maxLength = Restaurant.NEIGHBORHOOD_MAX)
        @Size(min = 1, max = Restaurant.NEIGHBORHOOD_MAX)
        @VisibleText
        @SafeText
        String neighborhood,

        @Schema(description = "Novo CEP, com 8 dígitos ou com hífen", pattern = PostalCode.DOCUMENTED_PATTERN)
        @Pattern(regexp = PostalCode.DOCUMENTED_PATTERN, message = PostalCode.MESSAGE)
        String postalCode,

        @Schema(description = "Código IBGE da nova cidade", example = "1721000")
        @Min(CityInfo.IBGE_CODE_MIN)
        @Max(CityInfo.IBGE_CODE_MAX)
        Integer cityId,

        @Schema(description = "Novo tipo de comida", example = "1")
        @Min(1)
        @Max(Short.MAX_VALUE)
        Integer cuisineId,

        @Schema(description = "Nova latitude")
        @DecimalMin(Restaurant.LAT_MIN)
        @DecimalMax(Restaurant.LAT_MAX)
        Double lat,

        @Schema(description = "Nova longitude")
        @DecimalMin(Restaurant.LNG_MIN)
        @DecimalMax(Restaurant.LNG_MAX)
        Double lng,

        @Schema(description = "hidden oculta, active reativa", example = "hidden")
        RestaurantStatus status) {

    public UpdateRestaurantRequest {
        name = RestaurantInputs.strip(name);
        address = RestaurantInputs.strip(address);
        neighborhood = RestaurantInputs.strip(neighborhood);
        postalCode = PostalCode.normalize(postalCode);
    }

    public boolean changesBeyondStatus() {
        return name != null || address != null || neighborhood != null || postalCode != null || cityId != null
                || cuisineId != null || lat != null || lng != null;
    }

    public RestaurantDetails applyTo(RestaurantDetails current) {
        return new RestaurantDetails(
                Objects.requireNonNullElse(name, current.name()),
                Objects.requireNonNullElse(address, current.address()),
                Objects.requireNonNullElse(neighborhood, current.neighborhood()),
                postalCode == null ? current.postalCode() : postalCode,
                Objects.requireNonNullElse(cityId, current.cityId()),
                cuisineId == null ? current.cuisineId() : Short.valueOf(cuisineId.shortValue()),
                Objects.requireNonNullElse(lat, current.lat()),
                Objects.requireNonNullElse(lng, current.lng()),
                Objects.requireNonNullElse(status, current.status()));
    }

}
