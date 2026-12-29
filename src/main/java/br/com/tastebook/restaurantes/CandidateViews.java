package br.com.tastebook.restaurantes;

import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.CandidateWarning;
import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import br.com.tastebook.restaurantes.dto.CandidateResponse;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CandidateViews {

    private final RestaurantCandidateRepository candidates;
    private final CityLookup cityLookup;
    private final CuisineRepository cuisines;

    List<CandidateResponse> toResponses(List<RestaurantCandidate> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<CandidateWarning>> warnings = warningsOf(items);
        Map<Integer, CityInfo> cities = cityLookup.findAll(
                items.stream().map(RestaurantCandidate::getCityId).collect(Collectors.toSet()));
        Map<Short, Cuisine> cuisineById = cuisines.findCuisines(
                        items.stream().map(RestaurantCandidate::getCuisineId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Cuisine::getId, Function.identity()));
        return items.stream()
                .map(item -> CandidateResponse.from(
                        item,
                        cities.get(item.getCityId()),
                        cuisineById.get(item.getCuisineId()),
                        warnings.getOrDefault(item.getId(), List.of())))
                .toList();
    }

    private Map<UUID, List<CandidateWarning>> warningsOf(List<RestaurantCandidate> items) {
        Set<UUID> ids = items.stream().map(RestaurantCandidate::getId).collect(Collectors.toSet());
        return candidates.findWarnings(ids).stream()
                .collect(Collectors.toMap(
                        RestaurantCandidateWarningRow::getId,
                        row -> warningsFrom(row)));
    }

    private static List<CandidateWarning> warningsFrom(RestaurantCandidateWarningRow row) {
        Map<CandidateWarning, Boolean> flags = new EnumMap<>(CandidateWarning.class);
        flags.put(CandidateWarning.same_name_in_city, Boolean.TRUE.equals(row.getSameNameInCity()));
        flags.put(CandidateWarning.same_name_and_address_in_city, Boolean.TRUE.equals(row.getSameNameAndAddressInCity()));
        flags.put(CandidateWarning.same_name_candidate, Boolean.TRUE.equals(row.getSameNameCandidate()));
        return flags.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey).toList();
    }

}
