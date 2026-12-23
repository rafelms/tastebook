package br.com.tastebook.localidades;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.domain.City;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CityLookup {

    private final CityRepository repository;

    @Transactional(readOnly = true)
    public CityInfo require(Integer id) {
        return repository.findCity(id)
                .map(this::toInfo)
                .orElseThrow(() -> new ApiException(ErrorType.BUSINESS_RULE, "Cidade não encontrada"));
    }

    @Transactional(readOnly = true)
    public Map<Integer, CityInfo> findAll(Collection<Integer> ids) {
        return repository.findCities(ids).stream()
                .map(this::toInfo)
                .collect(Collectors.toMap(CityInfo::id, Function.identity()));
    }

    private CityInfo toInfo(City city) {
        return new CityInfo(city.getId(), city.getName(), city.getState());
    }

}
