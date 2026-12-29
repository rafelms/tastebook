package br.com.tastebook.restaurantes.dto;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.CandidateSource;
import br.com.tastebook.restaurantes.domain.CandidateStatus;
import br.com.tastebook.restaurantes.domain.CandidateWarning;
import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Candidato a restaurante, como a equipe o vê")
public record CandidateResponse(
        @Schema(description = "Identificador do candidato") UUID id,
        @Schema(description = "Base de origem") CandidateSource source,
        @Schema(description = "Identificador na base de origem") String sourceId,
        @Schema(description = "Nome") String name,
        @Schema(description = "Endereço, se a base trouxer") String address,
        @Schema(description = "Bairro, se houver") String neighborhood,
        @Schema(description = "CEP com 8 dígitos, se houver") String postalCode,
        @Schema(description = "Cidade") RestaurantCityResponse city,
        @Schema(description = "Tipo de comida") CuisineResponse cuisine,
        @Schema(description = "Latitude") double lat,
        @Schema(description = "Longitude") double lng,
        @Schema(description = "Confiança da base, de 0 a 1") BigDecimal confidence,
        @Schema(description = "Situação: pending, approved ou discarded") CandidateStatus status,
        @Schema(description = "Restaurante gerado, só quando aprovado") UUID restaurantId,
        @Schema(description = "Avisos: same_name_in_city, same_name_and_address_in_city, same_name_candidate")
        List<CandidateWarning> warnings,
        @Schema(description = "Data da importação") Instant createdAt,
        @Schema(description = "Data da última alteração") Instant updatedAt) {

    public static CandidateResponse from(
            RestaurantCandidate candidate, CityInfo city, Cuisine cuisine, List<CandidateWarning> warnings) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getSource(),
                candidate.getSourceId(),
                candidate.getName(),
                candidate.getAddress(),
                candidate.getNeighborhood(),
                candidate.getPostalCode(),
                RestaurantCityResponse.from(city),
                CuisineResponse.from(cuisine),
                candidate.getLat(),
                candidate.getLng(),
                candidate.getConfidence(),
                candidate.getStatus(),
                candidate.getRestaurantId(),
                warnings,
                candidate.getCreatedAt(),
                candidate.getUpdatedAt());
    }

}
